package ru.realdocs.compat;

import java.util.Random;

/**
 * Real-time stateful 48 kHz mono 16-bit PCM acoustic DSP for the checkpoint shutter window intercom.
 *
 * Two modes:
 * 1) INTERCOM ON (booth speakerphone):
 *    - 2nd-order Butterworth HPF @ 310 Hz (removes low rumble & mic plosives)
 *    - 2nd-order Butterworth LPF @ 3200 Hz (authentic intercom/telephone bandwidth)
 *    - Peaking EQ +4.2 dB @ 1450 Hz, Q=1.35 (crisp metal-grille speech clarity)
 *    - Soft-knee dynamic compressor / AGC (attack 4 ms, release 75 ms, balanced intelligibility)
 *    - Warm analog speaker soft saturation (75% wet tanh curve — warm, never harsh)
 *    - Voice-gated subtle speaker floor (-52 dBFS pink-filtered warmth ONLY while speaking; silent during pauses)
 *
 * 2) SHUTTER CLOSED, INTERCOM OFF (physical acoustic muffling through steel slats & glass):
 *    - Cascaded 2nd-order LPF @ 480 Hz + 1st-order LPF @ 650 Hz
 *    - -10.5 dB attenuation (0.30x) so outside voices sound naturally muffled behind steel
 */
public final class IntercomAudioDsp {
   private static final double SAMPLE_RATE = 48000.0;

   // Intercom chain biquads
   private final Biquad hpf = Biquad.highPass(310.0, 0.7071, SAMPLE_RATE);
   private final Biquad lpf = Biquad.lowPass(3200.0, 0.7071, SAMPLE_RATE);
   private final Biquad presence = Biquad.peaking(1450.0, 1.35, 4.2, SAMPLE_RATE);
   // Subtle speaker body resonance at 680 Hz (+1.8 dB, Q=2.0)
   private final Biquad body = Biquad.peaking(680.0, 2.0, 1.8, SAMPLE_RATE);

   // Muffled closed-shutter chain
   private final Biquad muffleLpf1 = Biquad.lowPass(480.0, 0.7071, SAMPLE_RATE);
   private final Biquad muffleLpf2 = Biquad.lowPass(680.0, 0.7071, SAMPLE_RATE);

   // Smooth compressor envelope & voice-gated breath floor
   private double env = 0.0;
   private double gateEnv = 0.0;
   private double pink0 = 0.0, pink1 = 0.0, pink2 = 0.0;
   private final Random rng = new Random(0x51A1E5D0L);

   private static final double ATTACK_COEFF = Math.exp(-1.0 / (0.004 * SAMPLE_RATE));
   private static final double RELEASE_COEFF = Math.exp(-1.0 / (0.075 * SAMPLE_RATE));
   private static final double GATE_ATTACK = Math.exp(-1.0 / (0.012 * SAMPLE_RATE));
   private static final double GATE_RELEASE = Math.exp(-1.0 / (0.140 * SAMPLE_RATE));

   public void reset() {
      this.hpf.reset();
      this.lpf.reset();
      this.presence.reset();
      this.body.reset();
      this.muffleLpf1.reset();
      this.muffleLpf2.reset();
      this.env = 0.0;
      this.gateEnv = 0.0;
      this.pink0 = this.pink1 = this.pink2 = 0.0;
   }

   /** Processes a 20 ms 48 kHz mono PCM frame in-place through the vintage checkpoint intercom speaker chain. */
   public short[] processIntercom(short[] in) {
      if (in == null || in.length == 0) {
         return in;
      }
      short[] out = new short[in.length];
      final double normTanh = Math.tanh(1.38);

      for (int i = 0; i < in.length; i++) {
         double x = in[i] / 32768.0;

         // 1. Bandpass + intercom presence & small speaker enclosure body
         x = this.hpf.process(x);
         x = this.lpf.process(x);
         x = this.presence.process(x);
         x = this.body.process(x);

         // 2. Smooth envelope follower for gentle soft-knee compression / AGC
         double ax = Math.abs(x);
         double coeff = ax > this.env ? ATTACK_COEFF : RELEASE_COEFF;
         this.env = coeff * this.env + (1.0 - coeff) * ax;

         double gain = 1.65; // gentle makeup so booth speaker sounds clear & present
         if (this.env > 0.14) {
            // 3.5:1 compression above -17 dBFS
            double over = this.env / 0.14;
            double compressed = Math.pow(over, 1.0 / 3.5);
            gain *= compressed / over;
         }
         x *= gain;

         // 3. Warm analog speaker saturation (75% wet tanh, 25% dry linear)
         double sat = Math.tanh(x * 1.38) / normTanh;
         x = 0.75 * sat + 0.25 * x;

         // 4. Voice-gated subtle warm speaker floor (-52 dBFS pink noise, 0 during silence!)
         double targetGate = this.env > 0.012 ? 1.0 : 0.0;
         double gc = targetGate > this.gateEnv ? GATE_ATTACK : GATE_RELEASE;
         this.gateEnv = gc * this.gateEnv + (1.0 - gc) * targetGate;
         if (this.gateEnv > 0.002) {
            double white = this.rng.nextDouble() * 2.0 - 1.0;
            this.pink0 = 0.997 * this.pink0 + white * 0.029;
            this.pink1 = 0.985 * this.pink1 + white * 0.032;
            this.pink2 = 0.950 * this.pink2 + white * 0.048;
            double pink = (this.pink0 + this.pink1 + this.pink2) * 0.35;
            x += pink * 0.0028 * this.gateEnv;
         }

         // 5. Output brickwall safety ceiling (-0.8 dBFS)
         if (x > 0.91) {
            x = 0.91 + 0.08 * Math.tanh((x - 0.91) * 8.0);
         } else if (x < -0.91) {
            x = -0.91 + 0.08 * Math.tanh((x + 0.91) * 8.0);
         }
         int s = (int)Math.round(x * 32767.0);
         out[i] = (short)Math.max(-32768, Math.min(32767, s));
      }
      return out;
   }

   /** Processes a 20 ms 48 kHz mono PCM frame for muffled speech passing through a closed steel shutter (intercom OFF). */
   public short[] processMuffled(short[] in) {
      if (in == null || in.length == 0) {
         return in;
      }
      short[] out = new short[in.length];
      for (int i = 0; i < in.length; i++) {
         double x = in[i] / 32768.0;
         x = this.muffleLpf1.process(x);
         x = this.muffleLpf2.process(x);
         x *= 0.30; // ~ -10.5 dB behind closed steel shutter
         int s = (int)Math.round(x * 32767.0);
         out[i] = (short)Math.max(-32768, Math.min(32767, s));
      }
      return out;
   }

   /** Standard Direct Form II Transposed 2nd-order Biquad filter (Robert Bristow-Johnson Audio EQ Cookbook). */
   private static final class Biquad {
      private final double b0, b1, b2, a1, a2;
      private double z1, z2;

      private Biquad(double b0, double b1, double b2, double a0, double a1, double a2) {
         this.b0 = b0 / a0;
         this.b1 = b1 / a0;
         this.b2 = b2 / a0;
         this.a1 = a1 / a0;
         this.a2 = a2 / a0;
      }

      double process(double x) {
         double y = this.b0 * x + this.z1;
         this.z1 = this.b1 * x - this.a1 * y + this.z2;
         this.z2 = this.b2 * x - this.a2 * y;
         return y;
      }

      void reset() {
         this.z1 = 0.0;
         this.z2 = 0.0;
      }

      static Biquad highPass(double fc, double q, double fs) {
         double w0 = 2.0 * Math.PI * fc / fs;
         double cos = Math.cos(w0);
         double alpha = Math.sin(w0) / (2.0 * q);
         return new Biquad((1.0 + cos) * 0.5, -(1.0 + cos), (1.0 + cos) * 0.5, 1.0 + alpha, -2.0 * cos, 1.0 - alpha);
      }

      static Biquad lowPass(double fc, double q, double fs) {
         double w0 = 2.0 * Math.PI * fc / fs;
         double cos = Math.cos(w0);
         double alpha = Math.sin(w0) / (2.0 * q);
         return new Biquad((1.0 - cos) * 0.5, 1.0 - cos, (1.0 - cos) * 0.5, 1.0 + alpha, -2.0 * cos, 1.0 - alpha);
      }

      static Biquad peaking(double fc, double q, double gainDb, double fs) {
         double a = Math.pow(10.0, gainDb / 40.0);
         double w0 = 2.0 * Math.PI * fc / fs;
         double cos = Math.cos(w0);
         double alpha = Math.sin(w0) / (2.0 * q);
         return new Biquad(1.0 + alpha * a, -2.0 * cos, 1.0 - alpha * a, 1.0 + alpha / a, -2.0 * cos, 1.0 - alpha / a);
      }
   }
}
