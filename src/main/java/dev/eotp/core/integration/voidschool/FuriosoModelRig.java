package dev.eotp.core.integration.voidschool;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

/** Shared bind meshes and joint poses on the original Furioso animation clock. */
final class FuriosoModelRig {
    interface Sink {
        // Coordinates are scratch space and must be consumed before returning.
        void draw(int material, short[] xyz, short[] uv, int color, float[] instance);
    }

    private static final class Mesh {
        final byte[] joints;
        final int jointCount;
        final float[] rest;
        final char[] corners;
        final short[] points, faces;
        short[] instanceFaces;

        Mesh(DataInputStream in) throws IOException {
            int size = in.readUnsignedShort();
            jointCount = in.readUnsignedByte();
            int faceCount = in.readUnsignedShort();
            if (size == 0 || jointCount == 0 || faceCount == 0) throw new IOException("Empty Furioso mesh");
            joints = new byte[size];
            in.readFully(joints);
            for (byte joint : joints) {
                if (Byte.toUnsignedInt(joint) >= jointCount) throw new IOException("Invalid Furioso bone");
            }
            rest = floats(in, size * 3);
            corners = new char[faceCount * 4];
            for (int i = 0; i < corners.length; i++) {
                corners[i] = in.readChar();
                if (corners[i] >= size) throw new IOException("Invalid Furioso corner");
            }
            points = new short[rest.length];
            faces = new short[corners.length * 3];
        }

        private void expand(short[] destination) {
            for (int i = 0; i < corners.length; i++) {
                int p = corners[i] * 3;
                destination[3*i] = points[p];
                destination[3*i+1] = points[p+1];
                destination[3*i+2] = points[p+2];
            }
        }

        short[] instance() {
            if (instanceFaces == null) {
                instanceFaces = new short[faces.length];
                for (int i = 0; i < points.length; i++) points[i] = (short) rest[i];
                expand(instanceFaces);
            }
            return instanceFaces;
        }

        short[] pose(Draw draw, Draw next, float u) {
            float[] m = draw.matrices;
            for (int i = 0; i < joints.length; i++) {
                int v = i * 3;
                double x = rest[v], y = rest[v+1], z = rest[v+2];
                int b = Byte.toUnsignedInt(joints[i]) * 12;
                for (int axis = 0; axis < 3; axis++, b += 4) {
                    double value = x*m[b] + y*m[b+1] + z*m[b+2] + m[b+3];
                    if (draw.groundClip && axis == 1) value = Math.max(0, value);
                    int delta = draw.corrections[axis] == null ? 0 : draw.corrections[axis][i];
                    double start = Math.rint(value) + delta;
                    if (next != draw) {
                        float[] b1 = next.matrices;
                        double dest = x*b1[b] + y*b1[b+1] + z*b1[b+2] + b1[b+3];
                        if (next.groundClip && axis == 1) dest = Math.max(0, dest);
                        int correction = next.corrections[axis] == null ? 0 : next.corrections[axis][i];
                        start += (Math.rint(dest) + correction - start) * u;
                    }
                    points[v + axis] = (short)Math.rint(start);
                }
            }
            expand(faces);
            return faces;
        }
    }

    private record Draw(Mesh mesh, short[] uv, int material, int color, float[] matrices,
                        boolean instance, boolean groundClip, short[][] corrections) {}

    final String[] materials;
    private final Draw[][] frames;

    FuriosoModelRig(InputStream source, int expectedFrames) throws IOException {
        try (var in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(source)))) {
            if (in.readInt() != 0x46534b31) throw new IOException("Invalid Furioso skeleton header");
            materials = new String[in.readUnsignedByte()];
            for (int i = 0; i < materials.length; i++) materials[i] = in.readUTF();
            Mesh[] meshes = new Mesh[in.readUnsignedShort()];
            for (int i = 0; i < meshes.length; i++) meshes[i] = new Mesh(in);
            short[][] uvs = new short[in.readUnsignedShort()][];
            for (int i = 0; i < uvs.length; i++) uvs[i] = shorts(in, 8 * in.readUnsignedShort());
            int count = in.readUnsignedShort();
            if (count != expectedFrames) throw new IOException("Unexpected Furioso pose count " + count);
            frames = new Draw[count][];
            for (int i = 0; i < count; i++) {
                Draw[] frame = new Draw[in.readUnsignedByte()];
                frames[i] = frame;
                for (int j = 0; j < frame.length; j++) {
                    int id = in.readUnsignedShort(), tex = in.readUnsignedShort();
                    int material = in.readUnsignedByte(), alpha = in.readUnsignedByte(), kind = in.readUnsignedByte();
                    if (id >= meshes.length || tex >= uvs.length || material >= materials.length || kind > 1)
                        throw new IOException("Invalid Furioso draw");
                    Mesh mesh = meshes[id];
                    if (uvs[tex].length != 2 * mesh.corners.length) throw new IOException("Invalid Furioso UV count");
                    boolean instance = kind == 1;
                    float[] matrices = floats(in, instance ? 12 : mesh.jointCount * 12);
                    boolean clip = false;
                    short[][] corrections = null;
                    if (!instance) {
                        clip = in.readBoolean();
                        int mask = in.readUnsignedByte();
                        corrections = new short[3][];
                        for (int axis = 0; axis < 3; axis++, mask >>>= 2) {
                            switch (mask & 3) {
                                case 1 -> {
                                    corrections[axis] = new short[mesh.joints.length];
                                    for (int p = 0; p < mesh.joints.length; p++) corrections[axis][p] = in.readByte();
                                }
                                case 2 -> corrections[axis] = shorts(in, mesh.joints.length);
                                case 3 -> throw new IOException("Invalid Furioso corrective channel");
                            }
                        }
                        if (mask != 0) throw new IOException("Invalid Furioso correction mask");
                    }
                    frame[j] = new Draw(mesh, uvs[tex], material, alpha << 24 | 0xffffff, matrices, instance, clip, corrections);
                }
            }
            if (in.read() != -1) throw new IOException("Trailing Furioso skeleton data");
        }
    }

    void draw(float clock, Sink sink) {
        int i = Math.clamp((int)clock,0,frames.length-1);
        float fraction = Math.clamp(clock-i,0,1);
        Draw[] frame = frames[i], future = frames[Math.min(i+1,frames.length-1)];
        for (int k=0;k<frame.length;k++) {
            Draw draw = frame[k], next = draw;
            if (fraction>0 && k<future.length) {
                Draw candidate = future[k];
                if (candidate.mesh == draw.mesh && candidate.material == draw.material &&
                        candidate.instance == draw.instance && candidate.uv == draw.uv)
                    next = candidate;
            }
            short[] xyz = draw.instance ? draw.mesh.instance() : draw.mesh.pose(draw,next,fraction);
            float[] basis = draw.instance ? draw.matrices : null;
            if (basis!=null && draw!=next) {
                basis = basis.clone();
                for(int j=0;j<basis.length;j++)basis[j]+=fraction*(next.matrices[j]-basis[j]);
            }
            sink.draw(draw.material, xyz, draw.uv, draw.color, basis);
        }
    }

    private static short[] shorts(DataInputStream in, int n) throws IOException {
        short[] out = new short[n];
        for (int i = 0; i < n; i++) out[i] = in.readShort();
        return out;
    }

    private static float[] floats(DataInputStream in, int n) throws IOException {
        float[] out = new float[n];
        for (int i = 0; i < n; i++) out[i] = in.readFloat();
        return out;
    }
}
