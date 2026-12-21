package ru.realdocs.compat;

import com.mojang.logging.LogUtils;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.Position;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.VolumeCategory;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoderMode;
import de.maxhenkel.voicechat.api.packets.EntitySoundPacket;
import de.maxhenkel.voicechat.api.packets.LocationalSoundPacket;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import ru.realdocs.L;
import ru.realdocs.blockentity.ShutterBE;

/**
 * Optional Simple Voice Chat plugin for the Border Checkpoint Shutter Window Intercom.
 * Loaded ONLY when Simple Voice Chat is installed — zero hard dependency!
 *
 * Fully thread-safe and immune to client sequenceNumber desync:
 * - Reads lock-free ShutterBE.ShutterSnapshot cache published from the main server thread.
 * - Builds LocationalSoundPacket directly from mic.locationalSoundPacketBuilder() so the packet
 *   keeps the microphone's true monotonic sequenceNumber (never resets to 0 on idle/channel reuse!),
 *   preserves the speaker's talking icon & player volume, and bypasses isolated-group drops.
 * - Places the speaker emitter in open air (+0.80 blocks on the listener's side) so solid walls
 *   and sound-occlusion mods (like Sound Physics Remastered) never silence the intercom speaker.
 * - Supports solo loopback self-test (/seal intercom test or Shift+Right-Click on intercom pillar)
 *   so a single player can hear their own DSP-processed intercom voice coming from the 3D window!
 */
@ForgeVoicechatPlugin
public class VoiceIntercomPlugin implements VoicechatPlugin {
   private static final Logger LOG = LogUtils.getLogger();
   private static final String CATEGORY_ID = "ss_intercom";
   private static final double SHUTTER_SPEAK_DIST_SQ = 6.5 * 6.5;
   private static final double INTERCOM_HEAR_DIST = 18.0;
   private static final double MUFFLED_HEAR_DIST = 8.0;
   private static final long IDLE_EXPIRE_MS = 45_000L;
   private static final long TX_HUD_INTERVAL_MS = 1_100L;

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
      IntercomState.markPluginLoaded();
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
      IntercomState.markServerStarted(true);
      try {
         VoicechatServerApi api = event.getVoicechat();
         VolumeCategory cat = api.volumeCategoryBuilder()
            .setId(CATEGORY_ID)
            .setName("Intercom")
            .setDescription("Signed & Sealed Checkpoint Intercom")
            .build();
         api.registerVolumeCategory(cat);
         this.categoryRegistered = true;
         IntercomState.markCategoryRegistered(true);
         LOG.info("[Signed & Sealed] Registered Simple Voice Chat category '{}'.", CATEGORY_ID);
      } catch (Throwable t) {
         this.categoryRegistered = false;
         IntercomState.markCategoryRegistered(false);
         LOG.warn("[Signed & Sealed] Could not register intercom volume category: {}", t.toString());
      }
   }

   private void onDisconnect(PlayerDisconnectedEvent e) {
      UUID uid = e.getPlayerUuid();
      IntercomState.clearLoopback(uid);
      SpeakerPipe p = this.pipes.remove(uid);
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
      IntercomState.markServerStarted(false);
   }

   private void onMicPacket(MicrophonePacketEvent event) {
      try {
         this.handleMicPacket(event);
      } catch (Throwable t) {
         IntercomState.recordError(t.getClass().getSimpleName() + ": " + t.getMessage());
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

      UUID speakerUuid = vcSpeaker.getUuid();
      boolean selfLoopback = IntercomState.isLoopback(speakerUuid);

      List<VoicechatConnection> oppositeConns = new ArrayList<>();
      List<VoicechatConnection> sameSideConns = new ArrayList<>();

      Position shutterCenter = api.createPosition(cx, cy, cz);
      Collection<de.maxhenkel.voicechat.api.ServerPlayer> nearby = api.getPlayersInRange(vcLevel, shutterCenter, Math.max(maxDist + 7.0, hearDist + 4.0));
      if (nearby != null) {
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
                  oppositeConns.add(lConn);
               }
            } else {
               double d2 = (lx - sx) * (lx - sx) + (ly - sy) * (ly - sy) + (lz - sz) * (lz - sz);
               if (d2 <= maxDistSq) {
                  sameSideConns.add(lConn);
               }
            }
         }
      }

      if (oppositeConns.isEmpty() && !selfLoopback) {
         return; // Nobody on the opposite side and solo test OFF -> leave standard proximity voice untouched
      }

      SpeakerPipe pipe = this.pipes.computeIfAbsent(speakerUuid, id -> new SpeakerPipe(api, speakerUuid));
      MicrophonePacket mic = event.getPacket();
      byte[] opus = mic.getOpusEncodedData();
      boolean hasAudio = opus != null && opus.length > 0;
      byte[] outOpus = hasAudio ? pipe.process(opus, intercomOn) : new byte[0];
      if (!hasAudio) {
         pipe.resetOnSilence();
      } else {
         IntercomState.recordPacket();
      }

      // 1. Multiplayer delivery to opposite-side listeners (preserving mic's monotonic sequenceNumber!)
      if (!oppositeConns.isEmpty()) {
         event.cancel();
         double emitSign = speakerSide > 0 ? -1.0 : 1.0;
         Position emitterPos = api.createPosition(cx + nx * emitSign * 0.80, cy + 0.17, cz + nz * emitSign * 0.80);

         LocationalSoundPacket.Builder<?> lb = mic.locationalSoundPacketBuilder()
            .opusEncodedData(outOpus)
            .position(emitterPos)
            .distance((float)hearDist);
         if (this.categoryRegistered) {
            lb.category(CATEGORY_ID);
         }
         LocationalSoundPacket locPacket = lb.build();
         for (VoicechatConnection lConn : oppositeConns) {
            api.sendLocationalSoundPacketTo(lConn, locPacket);
         }

         // Forward unaltered proximity voice to same-side listeners
         if (!sameSideConns.isEmpty()) {
            EntitySoundPacket rawPacket = mic.entitySoundPacketBuilder().build();
            for (VoicechatConnection lConn : sameSideConns) {
               api.sendEntitySoundPacketTo(lConn, rawPacket);
            }
         }
      }

      // 2. Solo Self-Test Loopback: send the exact DSP-processed audio back from the 3D window speaker to the speaker!
      if (selfLoopback && senderConn.isConnected() && !senderConn.isDisabled()) {
         double selfSign = speakerSide > 0 ? 1.0 : -1.0;
         Position selfEmitterPos = api.createPosition(cx + nx * selfSign * 0.55, cy + 0.17, cz + nz * selfSign * 0.55);
         LocationalSoundPacket.Builder<?> selfBuilder = mic.locationalSoundPacketBuilder()
            .channelId(pipe.loopbackChannelId)
            .opusEncodedData(outOpus)
            .position(selfEmitterPos)
            .distance((float)hearDist);
         if (this.categoryRegistered) {
            selfBuilder.category(CATEGORY_ID);
         }
         api.sendLocationalSoundPacketTo(senderConn, selfBuilder.build());
      }

      // 3. Subtle live TX feedback on actionbar (rate-limited, dispatched safely on the server thread)
      long now = System.currentTimeMillis();
      if (hasAudio && (selfLoopback || intercomOn) && now - pipe.lastTxHudMs >= TX_HUD_INTERVAL_MS) {
         pipe.lastTxHudMs = now;
         MinecraftServer srv = sl.getServer();
         if (srv != null) {
            final boolean fbLoop = selfLoopback;
            final boolean fbIntercom = intercomOn;
            srv.execute(() -> {
               if (!speaker.isRemoved()) {
                  String key = fbLoop
                     ? (fbIntercom ? "● [ТЕСТ ИНТЕРКОМА] Передача через динамик КПП" : "● [ТЕСТ КПП] Приглушённый звук через закрытую ставню")
                     : "● [ИНТЕРКОМ КПП] Передача активна";
                  speaker.displayClientMessage(
                     L.c(L.k(key)).withStyle(fbIntercom ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                     true
                  );
               }
            });
         }
      }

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
      final UUID loopbackChannelId;
      private boolean lastMode;
      volatile long lastUsedMs = System.currentTimeMillis();
      volatile long lastTxHudMs;

      SpeakerPipe(VoicechatServerApi api, UUID speakerUuid) {
         this.loopbackChannelId = UUID.nameUUIDFromBytes(("ss_ic_loop:" + speakerUuid).getBytes(StandardCharsets.UTF_8));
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
         try { if (this.decoder != null && !this.decoder.isClosed()) this.decoder.close(); } catch (Exception ignored) {}
         try { if (this.encoder != null && !this.encoder.isClosed()) this.encoder.close(); } catch (Exception ignored) {}
      }
   }
}
