package dev.eotp.core.compat.emberae;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class EmberAmountsTest {
    @Test void rejectsInvalidNativeValues(){for(double n:new double[]{-1,0,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY})assertEquals(0,EmberAmounts.fromNative(n));}
    @Test void preservesFractionalNativeEnergy(){assertEquals(1125,EmberAmounts.fromNative(1.125));assertEquals(1.125,EmberAmounts.toNative(1125));assertEquals(32_000,EmberAmounts.fromNative(32));}
    @Test void neverCreatesEnergyByRounding(){for(double n:new double[]{.0009,.001,1.001,37.12345,23999.9999})assertTrue(EmberAmounts.toNative(EmberAmounts.fromNative(n))<=n);}
    @Test void preservesEveryMilliBoundary(){for(long units=1;units<=100000;units++)assertEquals(units,EmberAmounts.fromNative(EmberAmounts.toNative(units)),"milli boundary "+units);}
    @Test void doesNotRoundUpAcrossBoundary(){for(long units=1;units<=10000;units++){double below=Math.nextDown(EmberAmounts.toNative(units));assertEquals(units-1,EmberAmounts.fromNative(below),"below boundary "+units);}}
    @Test void followsCopperCellCapacity(){assertEquals(24000.0,EmberAmounts.toNative(EmberAmounts.INTERFACE_CAPACITY));}
}
