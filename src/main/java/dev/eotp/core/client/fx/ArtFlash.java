package dev.eotp.core.client.fx;

public final class ArtFlash {
    private ArtFlash(){}
    private static final double[][] PULSES={
        {0,.28475,7.15975,2.05,.8073},{3,-.18525,6.45975,2.05,.8073},{5,.06475,5.37975,2.05,.8073},
        {8,.77475,4.77975,2.05,.8073},{11,2.66475,7.15975,2.05,.8073},{14,3.41475,6.67975,2.05,.8073},
        {16,3.32475,5.45975,2.05,.8073},{20,2.42475,4.76975,2.05,.8073},{23,1.74475,5.43975,2.05,.9384},
        {59,1.9,.77,.91,1.8285}
    };

    public static void draw(InkMesh mesh,double dt){
        for(double[] pulse:PULSES){
            double frame=dt*1.5-pulse[0];
            if(frame<0||frame>=11)continue;
            double radius=pulse[4]*2.7*(1+.17*(1-Math.exp(-frame*.65)));
            mesh.select(35,0,frame/30.);
            mesh.card(pulse[1],pulse[2],pulse[3]+.03,radius,radius,0,
                    InkMesh.alpha(-1,Math.exp(-frame/2.8)));
        }
    }
}
