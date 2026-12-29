package dev.eotp.core.integration.fieryiron;

import java.io.*;
import java.util.Objects;

final class OdachiRidge {
    static final float[][] AT=new float[27][25];
    static {
        try(var in=new DataInputStream(Objects.requireNonNull(OdachiRidge.class.getResourceAsStream(
                "/assets/eotp_core/fiery_iron/straight_ridge.bin")))){
            for(float[] frame:AT) for(int j=0;j<frame.length;j++) frame[j]=in.readFloat();
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
}
