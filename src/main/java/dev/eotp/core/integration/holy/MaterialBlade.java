package dev.eotp.core.integration.holy;

import java.io.*;
import java.util.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Continuous contact with the visible, uniformly scaled triangles of the material slash. */
final class MaterialBlade {
    private static final double EPS = 1e-9;
    private static final Vec3[] AXES = {new Vec3(1,0,0), new Vec3(0,1,0), new Vec3(0,0,1)};
    private record Pose(float scale, Vec3 center) {}
    private record Mesh(Vec3[] vertices, int[][] triangles, Pose[] poses) {}
    record Contact(double time, Vec3 point) {}
    private final Mesh[] meshes;
    final int frames;

    private MaterialBlade(DataInputStream in) throws IOException {
        if (in.readInt() != 0x4d534831) throw new IOException("Unsupported blade mesh");
        frames = in.readUnsignedByte();
        meshes = new Mesh[in.readUnsignedShort()];
        for (int m=0; m<meshes.length; m++) {
            Vec3[] points = new Vec3[in.readUnsignedShort()];
            for (int i=0; i<points.length; i++) points[i]=vector(in);
            int[][] faces = new int[in.readUnsignedShort()][3];
            for (int[] face : faces) for (int i=0;i<3;i++) face[i]=in.readUnsignedByte();
            Pose[] poses = new Pose[frames];
            for (int i=0;i<frames;i++) poses[i]=new Pose(in.readFloat(),vector(in));
            meshes[m]=new Mesh(points,faces,poses);
        }
    }

    /** Read-only view of the collision path. Never caches entity-specific state. */
    void sample(int i,double frame,double[] out){
        int base=Math.clamp((int)frame,0,frames-1);
        Pose[] poses=meshes[i*4].poses;
        Pose q=poses[base],r=poses[Math.min(base+1,frames-1)];
        double u=Math.clamp(frame-base,0.,1.);
        out[0]=Math.fma(r.center.x-q.center.x,u,q.center.x);
        out[1]=Math.fma(r.center.y-q.center.y,u,q.center.y);
        out[2]=Math.fma(r.center.z-q.center.z,u,q.center.z);
        out[3]=Math.fma(r.scale-q.scale,u,q.scale);
    }

    static MaterialBlade load() {
        try (var in=new DataInputStream(new BufferedInputStream(Objects.requireNonNull(
                MaterialBlade.class.getResourceAsStream("/data/eotp_core/trinity_material/path.bin"))))) {
            return new MaterialBlade(in);
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    private static Vec3 vector(DataInput in) throws IOException {
        return new Vec3(in.readFloat(),in.readFloat(),in.readFloat());
    }

    static final class Frame {
        private final List<Sweep> sweeps=new ArrayList<>();
        AABB bounds;
        Contact firstContact(AABB box) {
            Contact best=null;
            for (Sweep sweep : sweeps) {
                if (!sweep.bounds.intersects(box)) continue;
                for (int[] tri : sweep.indices) {
                    Contact hit=sweep.intersect(tri,box,best==null?1:best.time);
                    if (hit!=null && (best==null || hit.time<best.time)) best=hit;
                }
            }
            return best;
        }
    }

    Frame sweep(int frame,Vec3 origin,float pitch,float yaw) {
        Frame result=new Frame();
        for (Mesh mesh : meshes) {
            Pose end=mesh.poses[frame];
            if (end.scale<.004f) continue;
            Pose start=mesh.poses[Math.max(0,frame-1)];
            if (start.scale<.004f) start=end;
            Vec3[] a=new Vec3[mesh.vertices.length], b=new Vec3[a.length];
            AABB bounds=null;
            for (int i=0;i<a.length;i++) {
                Vec3 v=mesh.vertices[i];
                a[i]=v.scale(start.scale).add(start.center).xRot(pitch).yRot(yaw).add(origin);
                b[i]=v.scale(end.scale).add(end.center).xRot(pitch).yRot(yaw).add(origin);
                AABB edge=new AABB(a[i],b[i]);
                bounds=bounds==null?edge:bounds.minmax(edge);
            }
            bounds=bounds.inflate(EPS);
            result.sweeps.add(new Sweep(a,b,mesh.triangles,bounds));
            result.bounds=result.bounds==null?bounds:result.bounds.minmax(bounds);
        }
        return result;
    }

    private record Sweep(Vec3[] before, Vec3[] after, int[][] indices, AABB bounds) {
        Contact intersect(int[] ids,AABB box,double limit) {
            Vec3 a=after[ids[0]], b=after[ids[1]], c=after[ids[2]];
            Vec3[] edges={b.subtract(a),c.subtract(b),a.subtract(c)};
            double[] time={0,limit};
            for (Vec3 axis:AXES) if (!overlaps(axis,box,ids,time)) return null;
            if (!overlaps(edges[0].cross(edges[1]),box,ids,time)) return null;
            for (Vec3 edge:edges) for (Vec3 axis:AXES)
                if (!overlaps(edge.cross(axis),box,ids,time)) return null;

            List<Vec3> patch=new ArrayList<>(3);
            for (int id:ids) patch.add(before[id].lerp(after[id],time[0]));
            for (int i=0;i<3&&!patch.isEmpty();i++) {
                patch=clip(patch,AXES[i],AXES[i].dot(new Vec3(box.minX,box.minY,box.minZ)));
                patch=clip(patch,AXES[i].scale(-1),-AXES[i].dot(new Vec3(box.maxX,box.maxY,box.maxZ)));
            }
            if (patch.isEmpty()) return null;
            Vec3 sum=Vec3.ZERO;
            for(Vec3 p:patch) sum=sum.add(p);
            return new Contact(time[0],sum.scale(1.0/patch.size()));
        }
        private boolean overlaps(Vec3 axis,AABB box,int[] ids,double[] time) {
            if(axis.lengthSqr()<1e-17) return true;
            Vec3 center=box.getCenter();
            double middle=axis.dot(center);
            double radius=(Math.abs(axis.x)*box.getXsize()+Math.abs(axis.y)*box.getYsize()+Math.abs(axis.z)*box.getZsize())*.5;
            double lo0=Double.POSITIVE_INFINITY,lo1=lo0,hi0=-lo0,hi1=-lo0;
            for(int id:ids) {
                double a=axis.dot(before[id])-middle,b=axis.dot(after[id])-middle;
                lo0=Math.min(lo0,a);lo1=Math.min(lo1,b);hi0=Math.max(hi0,a);hi1=Math.max(hi1,b);
            }
            return restrict(lo0-radius,lo1-radius,time)&&restrict(-hi0-radius,-hi1-radius,time);
        }
    }

    private static boolean restrict(double a,double b,double[] time) {
        if(a>0&&b>0) return false;
        if(a>0) time[0]=Math.max(time[0],a/(a-b));
        if(b>0) time[1]=Math.min(time[1],a/(a-b));
        return time[0]<=time[1];
    }
    private static List<Vec3> clip(List<Vec3> polygon,Vec3 axis,double bound) {
        var out=new ArrayList<Vec3>();
        for(int i=0;i<polygon.size();i++) {
            Vec3 a=polygon.get(i),b=polygon.get((i+1)%polygon.size());
            double da=axis.dot(a)-bound,db=axis.dot(b)-bound;
            if(da>=-EPS) out.add(a);
            if((da>=0)!=(db>=0)) out.add(a.lerp(b,da/(da-db)));
        }
        return out;
    }
}
