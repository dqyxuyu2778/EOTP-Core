package dev.eotp.core.client.fx;

/** Original key poses, evaluated between 30 Hz samples. Authored cuts and the
 * entrance into the independent island shot are intentionally discontinuous. */
public final class RiteCamera {
    private RiteCamera(){}
    public static void evaluate(int tier,float[][] track,float frame,float[] result){
        int n=Math.clamp((int)frame,0,track.length-1);
        float[] a=track[n],b=track[Math.min(n+1,track.length-1)];
        float f=Math.clamp(frame-n,0f,1f);
        if((tier!=2&&n==100)||n==track.length-2||Math.abs(a[3]-b[3])>45||Math.abs(a[4]-b[4])>45)f=0;
        for(int i=0;i<11;i++){
            // Preserve cut boundaries for the screen flash envelope.
            float gain=(i==9&&(a[9]<-999||b[9]<-999))?0:f;
            result[i]=a[i]+(b[i]-a[i])*gain;
        }
    }
}
