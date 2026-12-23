import java.io.*;
import java.nio.*;

/**
 * Generates app/src/main/res/raw/rest_over.wav: a loud rising three-note call, played twice.
 * Run: java tools/RestOverSound.java app/src/main/res/raw/rest_over.wav
 */
public class RestOverSound {
    static final int RATE = 22050;

    public static void main(String[] args) throws IOException {
        double[] out = new double[(int) (RATE * 1.75)];
        // High enough for small phone speakers and to stand out from music.
        double[] notes = {988, 1319, 1760};
        for (int round = 0; round < 2; round++) {
            for (int n = 0; n < 3; n++) {
                boolean last = n == 2;
                note(out, round * 0.78 + n * 0.15, notes[n], last ? 0.42 : 0.14);
            }
        }
        double peak = 0;
        for (double v : out) peak = Math.max(peak, Math.abs(v));
        ByteBuffer b = ByteBuffer.allocate(44 + out.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + out.length * 2).put("WAVEfmt ".getBytes()).putInt(16);
        b.putShort((short) 1).putShort((short) 1).putInt(RATE).putInt(RATE * 2).putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes()).putInt(out.length * 2);
        for (double v : out) b.putShort((short) Math.round(v / peak * 0.97 * 32767));
        try (FileOutputStream f = new FileOutputStream(args[0])) { f.write(b.array()); }
    }

    static void note(double[] out, double at, double hz, double len) {
        int start = (int) (at * RATE), count = (int) (len * RATE);
        for (int i = 0; i < count && start + i < out.length; i++) {
            double t = i / (double) RATE;
            double envelope = Math.min(1, t / 0.004) * Math.min(1, (len - t) / 0.03) * Math.exp(-t * 1.6);
            double wave = Math.sin(2 * Math.PI * hz * t) + 0.45 * Math.sin(4 * Math.PI * hz * t) + 0.25 * Math.sin(6 * Math.PI * hz * t);
            out[start + i] += Math.tanh(1.8 * wave) * envelope; // soft clipping: fuller, so louder at the same peak
        }
    }
}
