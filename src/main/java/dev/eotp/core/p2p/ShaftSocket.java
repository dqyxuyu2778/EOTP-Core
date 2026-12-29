package dev.eotp.core.p2p;

/** Implemented on Create's simple shaft BE. Only create:shaft receives a non-null link. */
public interface ShaftSocket {
    ShaftLink eotp$shaftLink();
    void eotp$shaftLink(ShaftLink link);
}
