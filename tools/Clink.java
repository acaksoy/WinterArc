import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Synthesizes res/raw/record_clink.wav: two quick bell-like strikes going up (G6 then C7),
 * the short "you did it" sound that plays after the record wheel.
 *
 * Run: java tools/Clink.java app/src/main/res/raw/record_clink.wav
 */
public class Clink {
    static final int RATE = 44_100;

    public static void main(String[] args) throws IOException {
        double seconds = 0.6;
        int n = (int) (RATE * seconds);
        double[] mix = new double[n];
        strike(mix, 0.000, 1567.98, 0.55);  // G6
        strike(mix, 0.085, 2093.00, 0.70);  // C7, a little louder: the "up" lands

        double peak = 0;
        for (double v : mix) peak = Math.max(peak, Math.abs(v));
        double gain = 0.85 / peak;           // leave headroom, never clip

        ByteBuffer pcm = ByteBuffer.allocate(n * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < n; i++) {
            double fadeOut = i > n - 2_000 ? (n - i) / 2_000.0 : 1.0;
            pcm.putShort((short) Math.round(mix[i] * gain * fadeOut * Short.MAX_VALUE));
        }
        try (FileOutputStream out = new FileOutputStream(args[0])) {
            out.write(wavHeader(n * 2));
            out.write(pcm.array());
        }
    }

    /** A bell partial set: inharmonic overtones that die away faster than the fundamental. */
    static void strike(double[] mix, double start, double freq, double amp) {
        double[] ratio = {1.0, 2.756, 5.404};
        double[] level = {1.0, 0.32, 0.12};
        double[] decay = {0.16, 0.07, 0.035};  // seconds to fall to 1/e
        int from = (int) (start * RATE);
        for (int i = from; i < mix.length; i++) {
            double t = (i - from) / (double) RATE;
            double attack = Math.min(1.0, t / 0.002);  // 2 ms, avoids a click
            double s = 0;
            for (int p = 0; p < ratio.length; p++) {
                double f = freq * ratio[p];
                if (f >= RATE / 2.0) continue;
                s += level[p] * Math.exp(-t / decay[p]) * Math.sin(2 * Math.PI * f * t);
            }
            mix[i] += amp * attack * s;
        }
    }

    static byte[] wavHeader(int dataBytes) {
        ByteBuffer h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
        h.put("RIFF".getBytes()).putInt(36 + dataBytes).put("WAVE".getBytes());
        h.put("fmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(RATE).putInt(RATE * 2).putShort((short) 2).putShort((short) 16);
        h.put("data".getBytes()).putInt(dataBytes);
        return h.array();
    }
}
