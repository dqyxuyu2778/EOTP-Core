package dev.eotp.core.integration.voidschool.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import org.joml.Matrix4f;

import static dev.eotp.core.integration.voidschool.client.NebulaFlareMesh.*;

/** Aimed block shots fly straight. Feed their saved positions to the game's original mesh. */
public final class NebulaPreview {
    private final NebulaFlareMesh mesh = new NebulaFlareMesh();

    public void emit(VertexConsumer out, Matrix4f view, double distance, double flight, double age) {
        mesh.begin(X, Y);
        double head = distance * Math.min(1, flight);
        var trace = new Trace(X.mul(head));
        for (int i = 1; i <= 6 && head > 0; i++) {
            head = Math.max(0, head - 1.2);
            if (!trace.append(X.mul(head))) break;
        }
        if (age < 0) mesh.flight(trace, X, flight * distance / 1.2, 0, 267, false);
        else mesh.burst(trace, X, distance / 1.2, age, 0, 267, false);
        emit(out, view, mesh.solid);
        emit(out, view, mesh.vapour);
    }

    private static void emit(VertexConsumer out, Matrix4f view, List<Face> faces) {
        for (var face : faces) {
            vertex(out, view, face.a(), face.ca());
            vertex(out, view, face.b(), face.cb());
            vertex(out, view, face.c(), face.cc());
            vertex(out, view, face.d(), face.cd());
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f view, P point, int color) {
        out.addVertex(view, (float)point.x(), (float)point.y(), (float)point.z()).setColor(color);
    }
}

