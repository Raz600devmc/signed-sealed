package ru.realdocs.compat;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.Position;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.packets.EntitySoundPacket;
import de.maxhenkel.voicechat.api.packets.LocationalSoundPacket;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import ru.realdocs.block.ShutterWindowBlock;
import ru.realdocs.blockentity.ShutterBE;

/**
 * Optional Simple Voice Chat plugin for the Border Checkpoint Shutter Window Intercom.
 * Loaded ONLY when Simple Voice Chat is installed — zero hard dependency!
 *
 * When a player speaks near a CLOSED ShutterWindowBlock:
 * - Listeners on the SAME side of the shutter hear normal unaltered voice.
 * - Listeners on the OPPOSITE side hear:
 *   * Vintage checkpoint speakerphone DSP (bandpass 310..3200Hz, presence EQ, soft-knee AGC,
 *     warm speaker saturation) emitted right from the shutter intercom grille when Intercom is ON;
 *   * Realistic muffled low-pass steel/glass attenuation when Intercom is OFF.
 * - When the shutter is OPEN, normal proximity voice passes completely untouched.
 */
@ForgeVoicechatPlugin
public class VoiceIntercomPlugin implements VoicechatPlugin {
   private static final double SHUTTER_SPEAK_DIST_SQ = 5.5 * 5.5;
   private static final double SHUTTER_HEAR_DIST_SQ = 14.0 * 14.0;
   private static final long IDLE_EXPIRE_MS = 12_000L;

   private final Map<UUID, SpeakerPipe> pipes = new ConcurrentHashMap<>();
   private long lastCleanupMs;

   @Override
   public String getPluginId() {
      return "signedsealed_intercom";
   }

   @Override
   public void initialize(VoicechatApi api) {
   }

   @Override
   public void registerEvents(EventRegistration registration) {
      registration.registerEvent(MicrophonePacketEvent.class, this::onMicPacket);
      registration.registerEvent(PlayerDisconnectedEvent.class, this::onDisconnect);
      registration.registerEvent(VoicechatServerStoppedEvent.class, this::onStopped);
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
   }

   private void onMicPacket(MicrophonePacketEvent event) {
      VoicechatConnection senderConn = event.getSenderConnection();
      if (senderConn == null || senderConn.getGroup() != null) {
         return; // Do not touch group/radio channels
      }
      Object rawPlayer = senderConn.getPlayer().getPlayer();
      if (!(rawPlayer instanceof ServerPlayer speaker)) {
         return;
      }
      if (!(speaker.level() instanceof ServerLevel sl)) {
         return;
      }

      // Fast O(1) check against loaded ShutterWindowBlocks in this dimension
      Set<BlockPos> shutters = ShutterBE.loadedIn(sl.dimension());
      if (shutters == null || shutters.isEmpty()) {
         return;
      }

      BlockPos bestPos = null;
      ShutterBE bestBe = null;
      Direction bestFacing = null;
      double bestDistSq = SHUTTER_SPEAK_DIST_SQ;

      double sx = speaker.getX();
      double sy = speaker.getEyeY();
      double sz = speaker.getZ();

      for (BlockPos bp : shutters) {
         double dx = sx - (bp.getX() + 0.5);
         double dy = sy - (bp.getY() + 0.5);
         double dz = sz - (bp.getZ() + 0.5);
         double d2 = dx * dx + dy * dy + dz * dz;
         if (d2 < bestDistSq && sl.isLoaded(bp)) {
            BlockState st = sl.getBlockState(bp);
            if (st.getBlock() instanceof ShutterWindowBlock && !st.getValue(ShutterWindowBlock.OPEN)
               && sl.getBlockEntity(bp) instanceof ShutterBE be) {
               bestDistSq = d2;
               bestPos = bp;
               bestBe = be;
               bestFacing = st.getValue(ShutterWindowBlock.FACING);
            }
         }
      }

      if (bestPos == null || bestBe == null || bestFacing == null) {
         return; // Not next to a closed shutter -> leave normal voice completely untouched
      }

      // Plane normal of the shutter window (facing vector)
      double nx = bestFacing.getStepX();
      double nz = bestFacing.getStepZ();
      double cx = bestPos.getX() + 0.5;
      double cy = bestPos.getY() + 0.55;
      double cz = bestPos.getZ() + 0.5;
      double speakerSide = (sx - cx) * nx + (sz - cz) * nz;
      if (Math.abs(speakerSide) < 0.05) {
         return;
      }

      VoicechatServerApi api = event.getVoicechat();
      MicrophonePacket mic = event.getPacket();
      byte[] opus = mic.getOpusEncodedData();
      boolean intercomOn = bestBe.intercom;

      // Check if ANY listener is actually on the opposite side of this closed shutter
      boolean anyOpposite = false;
      double maxDist = api.getVoiceChatDistance();
      double maxDistSq = maxDist * maxDist;
      for (ServerPlayer p : sl.players()) {
         if (p == speaker) continue;
         double d2 = p.distanceToSqr(sx, sy, sz);
         if (d2 > maxDistSq && p.distanceToSqr(cx, cy, cz) > SHUTTER_HEAR_DIST_SQ) continue;
         double listenerSide = (p.getX() - cx) * nx + (p.getZ() - cz) * nz;
         if (listenerSide * speakerSide < 0.0) {
            anyOpposite = true;
            break;
         }
      }
      if (!anyOpposite) {
         return; // Everyone listening is on the same side of the booth — zero DSP overhead!
      }

      // Cancel default broadcast so we route clean voice to same-side & DSP voice to opposite-side!
      event.cancel();

      // Process Opus -> 48 kHz PCM -> Intercom/Muffled DSP -> Opus (stateful per speaker)
      byte[] processedOpus = opus;
      if (opus != null && opus.length > 0) {
         SpeakerPipe pipe = this.pipes.computeIfAbsent(speaker.getUUID(), id -> new SpeakerPipe(api));
         processedOpus = pipe.process(opus, intercomOn);
      } else {
         SpeakerPipe pipe = this.pipes.get(speaker.getUUID());
         if (pipe != null) {
            pipe.resetOnSilence();
         }
      }

      // Compute speaker grille emitter position on the opposite face of the closed shutter
      double emitSign = speakerSide > 0 ? -1.0 : 1.0;
      Position emitterPos = api.createPosition(cx + nx * emitSign * 0.42, cy, cz + nz * emitSign * 0.42);

      EntitySoundPacket rawPacket = mic.entitySoundPacketBuilder().build();
      LocationalSoundPacket dspPacket = mic.locationalSoundPacketBuilder()
         .opusEncodedData(processedOpus)
         .position(emitterPos)
         .distance(intercomOn ? 14.0F : 7.0F)
         .build();

      for (ServerPlayer listener : sl.players()) {
         if (listener == speaker) continue;
         VoicechatConnection lConn = api.getConnectionOf(listener.getUUID());
         if (lConn == null || !lConn.isInstalled() || lConn.isDisabled()) continue;

         double listenerSide = (listener.getX() - cx) * nx + (listener.getZ() - cz) * nz;
         if (listenerSide * speakerSide < 0.0) {
            // Across the closed shutter -> send DSP-processed audio coming right out of the intercom speaker!
            if (listener.distanceToSqr(cx, cy, cz) <= (intercomOn ? SHUTTER_HEAR_DIST_SQ : 49.0)) {
               api.sendLocationalSoundPacketTo(lConn, dspPacket);
            }
         } else {
            // Same side of the booth -> crystal-clear unaltered proximity voice
            if (listener.distanceToSqr(sx, sy, sz) <= maxDistSq) {
               api.sendEntitySoundPacketTo(lConn, rawPacket);
            }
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
      volatile long lastUsedMs = System.currentTimeMillis();

      SpeakerPipe(VoicechatServerApi api) {
         this.decoder = api.createDecoder();
         this.encoder = api.createEncoder();
      }

      synchronized byte[] process(byte[] opus, boolean intercomOn) {
         this.lastUsedMs = System.currentTimeMillis();
         if (this.decoder == null || this.encoder == null || this.decoder.isClosed() || this.encoder.isClosed()) {
            return opus;
         }
         if (intercomOn != this.lastMode) {
            this.dsp.reset();
            this.lastMode = intercomOn;
         }
         short[] pcm = this.decoder.decode(opus);
         if (pcm == null || pcm.length == 0) {
            return opus;
         }
         short[] fx = intercomOn ? this.dsp.processIntercom(pcm) : this.dsp.processMuffled(pcm);
         return this.encoder.encode(fx);
      }

      synchronized void resetOnSilence() {
         this.lastUsedMs = System.currentTimeMillis();
         if (this.decoder != null && !this.decoder.isClosed()) {
            this.decoder.resetState();
         }
         if (this.encoder != null && !this.encoder.isClosed()) {
            this.encoder.resetState();
         }
         this.dsp.reset();
      }

      synchronized void close() {
         try { if (this.decoder != null && !this.decoder.isClosed()) this.decoder.close(); } catch (Exception ignored) {}
         try { if (this.encoder != null && !this.encoder.isClosed()) this.encoder.close(); } catch (Exception ignored) {}
      }
   }
}
