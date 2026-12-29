package dev.eotp.core.integration.revelation;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;

/** Transparent back and front breakers of the approved ocean drawing, in pillar radii. */
final class PillarWaves {
    static final int WIDTH=288, HEIGHT=160;
    private static final int[] TOP={0xffc4fffc,0xff32c8e8,0xff5ed8ea}, BOTTOM={0x422479ab,0x9e268cba,0xff299ed0};
    private static final double[] TOP_BAND={0,.1,.23}, BOTTOM_BAND={1,.68,.43};
    private final BufferedImage image=new BufferedImage(WIDTH*2,HEIGHT*2,BufferedImage.TYPE_INT_ARGB);
    private final int[] pixels=((DataBufferInt)image.getRaster().getDataBuffer()).getData();

    int[] at(int frame) {
        Arrays.fill(pixels,0);
        draw((frame+8)/24.,0);
        if(frame>=88)draw((frame-88)/24.,1);
        return pixels;
    }

    private record Packet(int index,double phase,double heading,double depth) {}
    private static double fract(double n){return n-Math.floor(n);}
    private static double hash(int i,int j){return fract(Math.sin(i*127.1+j*311.7)*43758.5453);}
    private void draw(double time,int sample) {
        var packets=new Packet[7];
        for(int i=0;i<7;i++){
            double age=time*.69+i*.417, head=2*Math.PI*fract(i*.61803+Math.floor(age)*.114);
            packets[i]=new Packet(i,fract(age),head,Math.sin(head));
        }
        Arrays.sort(packets,java.util.Comparator.comparingDouble(Packet::depth));
        for(var wave:packets){
            int left=wave.depth()>=0?WIDTH:0, top=sample*HEIGHT;
            var g=image.createGraphics();
            try{
                g.setClip(left,top,WIDTH,HEIGHT);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
                g.translate(left+WIDTH*.5,top+HEIGHT*.5);
                g.scale(46,46);
                drawPacket(g,time,wave);
            }finally{g.dispose();}
        }
    }

    private static void drawPacket(Graphics2D g,double t,Packet w){
        int i=w.index();double phase=w.phase();
        double amp=Math.min(1,Math.min(phase*6,(1-phase)*5));
        double rad=.76+1.54*phase, span=.54+.28*Math.sin(phase*Math.PI);
        double swell=(.24+.47*Math.sin(phase*Math.PI))*(.95+.15*Math.sin(i));
        double yy=.61+.30*w.depth()*rad;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)amp));
        double[] pt=new double[2];
        for(int layer=0;layer<3;layer++){
            var shape=new Path2D.Double();
            for(int j=0;j<=32;j++){
                point(w,t,rad,span,swell,j/16.-1,TOP_BAND[layer],pt);
                if(j==0)shape.moveTo(pt[0],pt[1]);else shape.lineTo(pt[0],pt[1]);
            }
            for(int j=32;j>=0;j--){
                point(w,t,rad,span,swell,j/16.-1,BOTTOM_BAND[layer],pt);
                shape.lineTo(pt[0],pt[1]);
            }
            shape.closePath();
            g.setPaint(new GradientPaint(0,(float)(yy-swell),new Color(TOP[layer],true),0,(float)(yy+.18),new Color(BOTTOM[layer],true)));
            g.fill(shape);
        }
        for(int j=0;j<6;j++){
            double u=(j-2.5)*.24,h=swell*(1-u*u)*(.18+.12*hash(j,i)),dir=Math.cos(w.heading());
            point(w,t,rad,span,swell,u,0,pt);
            double x=pt[0],y=pt[1];
            var lip=new Path2D.Double();lip.moveTo(x-.11,y+.09);
            lip.curveTo(x-.08,y-h,x+dir*.12,y-h*1.55,x+dir*.20,y-h*.25);
            lip.quadTo(x+dir*.09,y-h*.75,x+.075,y+.035);lip.closePath();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,(float)(amp*(.65+.35*Math.cos(u)))));
            g.setColor(new Color(j%2==1?0xddfffa:0xf3ffff));g.fill(lip);
            if(phase>.25&&phase<.90){
                double fly=fract(phase*2.4+j*.31),sx=x+dir*fly*.27+.06*Math.sin(j*8),sy=y-.29*Math.sin(Math.PI*fly)-h;
                double rx=.018+.012*(1-fly);
                var drop=new Ellipse2D.Double(sx-rx,sy-.03,2*rx,.06);
                g.setColor(new Color(0xe5fffc));
                g.fill(AffineTransform.getRotateInstance(-.4,sx,sy).createTransformedShape(drop));
            }
        }
    }
    private static void point(Packet w,double t,double rad,double span,double swell,double u,double band,double[] p){
        double a=w.heading()+u*span,taper=1-u*u;
        double h=Math.pow(taper,1.3)*swell*(.85+.13*Math.sin(u*8+w.index()+t*2)+.06*Math.sin(u*17-w.index()));
        double rr=rad+band*.30*taper+h*.19+u*.045*Math.sin(w.index());
        p[0]=Math.cos(a)*rr;p[1]=.61+.30*Math.sin(a)*rr-h*(1-band)+band*.12*taper;
    }
}
