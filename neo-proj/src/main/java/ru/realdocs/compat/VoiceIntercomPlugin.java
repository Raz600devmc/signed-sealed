package ru.realdocs.compat;

import com.mojang.logging.LogUtils;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.Position;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.VolumeCategory;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoderMode;
import de.maxhenkel.voicechat.api.packets.EntitySoundPacket;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import ru.realdocs.blockentity.ShutterBE;

/**
 * Optional Simple Voice Chat plugin for the Border Checkpoint Shutter Window Intercom.
 * Loaded ONLY when Simple Voice Chat is installed — zero hard dependency!
 *
 * Fully thread-safe (never calls Level.getBlockEntity/getBlockState off the server thread):
 * - Reads lock-free ShutterBE.ShutterSnapshot cache published from the main server thread.
 * - Uses Simple Voice Chat's official LocationalAudioChannel with a dedicated channelId per speaker+window
 *   so intercom audio NEVER collides with the speaker's normal proximity EntitySoundPacket channel.
 * - Places the speaker emitter cleanly in open air (+0.85 blocks on the listener's side) so solid walls
 *   or sound-occlusion mods (like Sound Physics Remastered) never silence the intercom speaker.
 * - Active whenever the Intercom LED is ON (even if shutter is open!) OR when the shutter is CLOSED (muffled).
 */
@ForgeVoicechatPlugin
public class VoiceIntercomPlugin implements VoicechatPlugin {
   private static final Logger LOG = LogUtils.getLogger();
   private static final String CATEGORY_ID = "ss_intercom";
   private static final double SHUTTER_SPEAK_DIST_SQ = 6.5 * 6.5;
   private static final double INTERCOM_HEAR_DIST = 18.0;
   private static final double MUFFLED_HEAR_DIST = 8.0;
   private static final long IDLE_EXPIRE_MS = 15_000L;

   private final Map<UUID, SpeakerPipe> pipes = new ConcurrentHashMap<>();
   private volatile boolean categoryRegistered;
   private volatile boolean loggedFirstError;
   private long lastCleanupMs;

   @Override
   public String getPluginId() {
      return "signedsealed_intercom";
   }

   @Override
   public void initialize(VoicechatApi api) {
      LOG.info("[Signed & Sealed] Simple Voice Chat Intercom plugin initialized.");
   }

   @Override
   public void registerEvents(EventRegistration registration) {
      registration.registerEvent(VoicechatServerStartedEvent.class, this::onServerStarted);
      registration.registerEvent(MicrophonePacketEvent.class, this::onMicPacket);
      registration.registerEvent(PlayerDisconnectedEvent.class, this::onDisconnect);
      registration.registerEvent(VoicechatServerStoppedEvent.class, this::onStopped);
   }

   private void onServerStarted(VoicechatServerStartedEvent event) {
      try {
         VoicechatServerApi api = event.getVoicechat();
         VolumeCategory cat = api.volumeCategoryBuilder()
            .setId(CATEGORY_ID)
            .setName("Intercom")
            .setDescription("Signed & Sealed Checkpoint Intercom")
            .build();
         api.registerVolumeCategory(cat);
         this.categoryRegistered = true;
         LOG.info("[Signed & Sealed] Registered Simple Voice Chat category '{}'.", CATEGORY_ID);
      } catch (Throwable t) {
         this.categoryRegistered = false;
         LOG.warn("[Signed & Sealed] Could not register intercom volume category: {}", t.toString());
      }
   }

   private void onDisconnect(PlayerDisconnectedEvent e) {
      SpeakerPipe p = this.pipes.remove(e.getPlayerUuid());
      if (p != null) {
         p.close();
      }
   }

   private void onStopped(VoicechatServerStoppedEvent e) {
      for (SpeakerPipe p : this.pipes.values()) {
         p.close();
      }
      this.pipes.clear();
      this.categoryRegistered = false;
   }

   private void onMicPacket(MicrophonePacketEvent event) {
      try {
         this.handleMicPacket(event);
      } catch (Throwable t) {
         if (!this.loggedFirstError) {
            this.loggedFirstError = true;
            LOG.error("[Signed & Sealed] Intercom voice DSP error (falling back to normal voice):", t);
         }
      }
   }

   private void handleMicPacket(MicrophonePacketEvent event) {
      VoicechatConnection senderConn = event.getSenderConnection();
      if (senderConn == null || senderConn.getGroup() != null) {
         return; // Do not interfere with group/radio voice channels
      }
      de.maxhenkel.voicechat.api.ServerPlayer vcSpeaker = senderConn.getPlayer();
      if (vcSpeaker == null) {
         return;
      }
      Object rawPlayer = vcSpeaker.getPlayer();
      if (!(rawPlayer instanceof ServerPlayer speaker) || !(speaker.level() instanceof ServerLevel sl)) {
         return;
      }

      ResourceKey<Level> dimKey = sl.dimension();
      Collection<ShutterBE.ShutterSnapshot> snapshots = ShutterBE.loadedSnapshots(dimKey);
      if (snapshots.isEmpty()) {
         return;
      }

      Position spPos = vcSpeaker.getPosition();
      double sx = spPos.getX();
      double sy = spPos.getY() + 1.5;
      double sz = spPos.getZ();

      // Find nearest active shutter (intercom ON works whether open or closed; closed+intercom OFF gives muffled audio)
      ShutterBE.ShutterSnapshot best = null;
      double bestScore = Double.MAX_VALUE;
      for (ShutterBE.ShutterSnapshot snap : snapshots) {
         if (snap.open && !snap.intercom) {
            continue; // Open window with intercom OFF -> normal proximity voice
         }
         double dx = sx - (snap.pos.getX() + 0.5);
         double dy = sy - (snap.pos.getY() + 0.55);
         double dz = sz - (snap.pos.getZ() + 0.5);
         double d2 = dx * dx + dy * dy + dz * dz;
         if (d2 < SHUTTER_SPEAK_DIST_SQ) {
            // Slightly prefer shutters with intercom actively ON if standing between two windows
            double score = snap.intercom ? d2 : (d2 + 12.0);
            if (score < bestScore) {
               bestScore = score;
               best = snap;
            }
         }
      }
      if (best == null) {
         return;
      }

      double nx = best.facing.getStepX();
      double nz = best.facing.getStepZ();
      double cx = best.pos.getX() + 0.5;
      double cy = best.pos.getY() + 0.55;
      double cz = best.pos.getZ() + 0.5;

      double speakerSide = (sx - cx) * nx + (sz - cz) * nz;
      if (Math.abs(speakerSide) < 0.04) {
         // Speaker pressed flush against the glass/tray: use facing look direction to determine which side they speak toward
         Vec3 look = speaker.getLookAngle();
         double ldot = look.x * nx + look.z * nz;
         speakerSide = Math.abs(ldot) >= 0.05 ? -ldot : 1.0;
      }

      VoicechatServerApi api = event.getVoicechat();
      de.maxhenkel.voicechat.api.ServerLevel vcLevel = vcSpeaker.getServerLevel();
      boolean intercomOn = best.intercom;
      double hearDist = intercomOn ? INTERCOM_HEAR_DIST : MUFFLED_HEAR_DIST;
      double hearDistSq = hearDist * hearDist;
      double maxDist = Math.max(16.0, api.getVoiceChatDistance());
      double maxDistSq = maxDist * maxDist;

      // Thread-safe player query via Simple Voice Chat API
      Position shutterCenter = api.createPosition(cx, cy, cz);
      Collection<de.maxhenkel.voicechat.api.ServerPlayer> nearby = api.getPlayersInRange(vcLevel, shutterCenter, Math.max(maxDist + 7.0, hearDist + 4.0));
      if (nearby == null || nearby.isEmpty()) {
         return;
      }

      UUID speakerUuid = vcSpeaker.getUuid();
      Set<UUID> oppositeUuids = new HashSet<>();
      List<VoicechatConnection> sameSideConns = new ArrayList<>();

      for (de.maxhenkel.voicechat.api.ServerPlayer vp : nearby) {
         UUID uid = vp.getUuid();
         if (speakerUuid.equals(uid)) {
            continue;
         }
         VoicechatConnection lConn = api.getConnectionOf(uid);
         if (lConn == null || !lConn.isConnected() || lConn.isDisabled()) {
            continue;
         }
         Position lp = vp.getPosition();
         double lx = lp.getX();
         double ly = lp.getY() + 1.5;
         double lz = lp.getZ();
         double listenerSide = (lx - cx) * nx + (lz - cz) * nz;

         if (listenerSide * speakerSide < 0.0) {
            double d2 = (lx - cx) * (lx - cx) + (ly - cy) * (ly - cy) + (lz - cz) * (lz - cz);
            if (d2 <= hearDistSq) {
               oppositeUuids.add(uid);
            }
         } else {
            double d2 = (lx - sx) * (lx - sx) + (ly - sy) * (ly - sy) + (lz - sz) * (lz - sz);
            if (d2 <= maxDistSq) {
               sameSideConns.add(lConn);
            }
         }
      }

      if (oppositeUuids.isEmpty()) {
         return; // Nobody on the opposite side -> leave standard proximity voice completely untouched
      }

      // Position emitter 0.85 blocks OUTSIDE the shutter face in open air on the listener's side (avoids block/SoundPhysics occlusion!)
      double emitSign = speakerSide > 0 ? -1.0 : 1.0;
      Position emitterPos = api.createPosition(cx + nx * emitSign * 0.85, cy + 0.17, cz + nz * emitSign * 0.85);

      SpeakerPipe pipe = this.pipes.computeIfAbsent(speakerUuid, id -> new SpeakerPipe(api));
      LocationalAudioChannel channel = pipe.ensureChannel(
         api, speakerUuid, dimKey, best.pos, emitSign > 0, vcLevel, emitterPos, (float)hearDist,
         this.categoryRegistered ? CATEGORY_ID : null
      );
      if (channel == null) {
         return; // Failed to obtain channel -> keep default voice untouched instead of silence
      }

      MicrophonePacket mic = event.getPacket();
      byte[] opus = mic.getOpusEncodedData();
      boolean hasAudio = opus != null && opus.length > 0;
      byte[] processedOpus = hasAudio ? pipe.process(opus, intercomOn) : null;

      // Cancel default broadcast ONLY once we are ready to send on both sides!
      event.cancel();

      // 1. Send DSP-processed intercom/muffled voice cleanly via dedicated LocationalAudioChannel to opposite-side listeners
      channel.updateLocation(emitterPos);
      channel.setDistance((float)hearDist);
      channel.setFilter(p -> oppositeUuids.contains(p.getUuid()));
      if (hasAudio && processedOpus != null && processedOpus.length > 0) {
         channel.send(processedOpus);
      } else {
         channel.flush();
         pipe.resetOnSilence();
      }

      // 2. Forward unaltered proximity voice to same-side listeners
      if (!sameSideConns.isEmpty()) {
         EntitySoundPacket rawPacket = mic.entitySoundPacketBuilder().build();
         for (VoicechatConnection lConn : sameSideConns) {
            api.sendEntitySoundPacketTo(lConn, rawPacket);
         }
      }

      long now = System.currentTimeMillis();
      if (now - this.lastCleanupMs > IDLE_EXPIRE_MS) {
         this.lastCleanupMs = now;
         this.pipes.entrySet().removeIf(entry -> {
            if (now - entry.getValue().lastUsedMs > IDLE_EXPIRE_MS) {
               entry.getValue().close();
               return true;
            }
            return false;
         });
      }
   }

   private static final class SpeakerPipe {
      private final OpusDecoder decoder;
      private final OpusEncoder encoder;
      private final IntercomAudioDsp dsp = new IntercomAudioDsp();
      private boolean lastMode;
      private LocationalAudioChannel channel;
      private ResourceKey<Level> channelDim;
      private BlockPos channelShutter;
      private boolean channelPosSide;
      volatile long lastUsedMs = System.currentTimeMillis();

      SpeakerPipe(VoicechatServerApi api) {
         OpusDecoder dec = null;
         OpusEncoder enc = null;
         try {
            dec = api.createDecoder();
            enc = api.createEncoder(OpusEncoderMode.VOIP);
         } catch (Throwable t) {
            LOG.warn("[Signed & Sealed] Could not initialize Opus DSP codecs (will pass raw intercom audio): {}", t.toString());
         }
         this.decoder = dec;
         this.encoder = enc;
      }

      synchronized LocationalAudioChannel ensureChannel(
         VoicechatServerApi api,
         UUID speakerUuid,
         ResourceKey<Level> dim,
         BlockPos shutterPos,
         boolean posSide,
         de.maxhenkel.voicechat.api.ServerLevel vcLevel,
         Position emitterPos,
         float dist,
         String category
      ) {
         this.lastUsedMs = System.currentTimeMillis();
         if (this.channel == null || this.channel.isClosed()
            || !dim.equals(this.channelDim)
            || !shutterPos.equals(this.channelShutter)
            || posSide != this.channelPosSide) {
            UUID chId = UUID.nameUUIDFromBytes(
               ("ss_ic:" + speakerUuid + ":" + dim.location() + ":" + shutterPos.asLong() + ":" + (posSide ? 1 : 0))
                  .getBytes(StandardCharsets.UTF_8)
            );
            LocationalAudioChannel ch = api.createLocationalAudioChannel(chId, vcLevel, emitterPos);
            if (ch != null) {
               ch.setDistance(dist);
               if (category != null) {
                  ch.setCategory(category);
               }
            }
            this.channel = ch;
            this.channelDim = dim;
            this.channelShutter = shutterPos.immutable();
            this.channelPosSide = posSide;
         }
         return this.channel;
      }

      synchronized byte[] process(byte[] opus, boolean intercomOn) {
         this.lastUsedMs = System.currentTimeMillis();
         if (this.decoder == null || this.encoder == null || this.decoder.isClosed() || this.encoder.isClosed()) {
            return opus;
         }
         try {
            if (intercomOn != this.lastMode) {
               this.dsp.reset();
               this.lastMode = intercomOn;
            }
            short[] pcm = this.decoder.decode(opus);
            if (pcm == null || pcm.length == 0) {
               return opus;
            }
            short[] fx = intercomOn ? this.dsp.processIntercom(pcm) : this.dsp.processMuffled(pcm);
            byte[] encoded = this.encoder.encode(fx);
            return (encoded != null && encoded.length > 0) ? encoded : opus;
         } catch (Throwable t) {
            return opus;
         }
      }

      synchronized void resetOnSilence() {
         this.lastUsedMs = System.currentTimeMillis();
         try { if (this.decoder != null && !this.decoder.isClosed()) this.decoder.resetState(); } catch (Exception ignored) {}
         try { if (this.encoder != null && !this.encoder.isClosed()) this.encoder.resetState(); } catch (Exception ignored) {}
         this.dsp.reset();
      }

      synchronized void close() {
         try { if (this.channel != null && !this.channel.isClosed()) this.channel.flush(); } catch (Exception ignored) {}
         this.channel = null;
         try { if (this.decoder != null && !this.decoder.isClosed()) this.decoder.close(); } catch (Exception ignored) {}
         try { if (this.encoder != null && !this.encoder.isClosed()) this.encoder.close(); } catch (Exception ignored) {}
      }
   }
}
