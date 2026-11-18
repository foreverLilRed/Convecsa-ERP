package db.migration;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V71__ReloadPlantillasDocumentosEstilo extends BaseJavaMigration {

    private static final String[] ONBOARDING = {
        "DOC-01", "DOC-02", "DOC-03", "DOC-04", "DOC-05", "DOC-06",
        "DOC-07", "DOC-08", "DOC-09", "DOC-10", "DOC-11", "DOC-12",
        "DOC-13", "DOC-14"
    };

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        for (String codigo : ONBOARDING) {
            String html = readResource("templates/onboarding/" + codigo.toLowerCase() + ".html");
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE plantillas_onboarding SET plantilla = ? WHERE codigo = ?")) {
                ps.setString(1, html);
                ps.setString(2, codigo);
                if (ps.executeUpdate() != 1) {
                    throw new IllegalStateException("No se actualizó plantillas_onboarding " + codigo);
                }
            }
        }
        actualizar(connection, "UPDATE plantillas_boleta SET plantilla = ? WHERE codigo = ?",
                readResource("templates/nominas/boleta-dual-a4.html"), "BOLETA-01");
        actualizar(connection, "UPDATE plantillas_contrato SET plantilla = ? WHERE codigo = ?",
                readResource("templates/contratos/plantillas/contrato-servicio-especifico.html"), "CSE");
    }

    private static void actualizar(Connection connection, String sql, String html, String codigo)
            throws Exception {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, html);
            ps.setString(2, codigo);
            if (ps.executeUpdate() != 1) {
                throw new IllegalStateException("No se actualizó la plantilla " + codigo);
            }
        }
    }

    private static String readResource(String path) throws IOException {
        try (InputStream in = V71__ReloadPlantillasDocumentosEstilo.class.getClassLoader()
                .getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("No se encontró " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
