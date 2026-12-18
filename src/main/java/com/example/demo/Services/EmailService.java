package com.example.demo.Services;

import com.example.demo.Models.SentEmail;
import com.example.demo.Models.User;
import jakarta.mail.internet.MimeMessage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional
public class EmailService {

    public static final String TYPE_WELCOME = "WELCOME";
    public static final String TYPE_PASSWORD_RESET = "PASSWORD_RESET";

    public static final String STATUS_SENT_SMTP = "SENT_SMTP";
    public static final String STATUS_SAVED_LOCAL = "SAVED_LOCAL";

    @PersistenceContext
    private EntityManager em;

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.username:}")
    private String smtpUsername;

    @Value("${spring.mail.password:}")
    private String smtpPassword;

    @Value("${harmony.base-url:http://127.0.0.1:8080}")
    private String defaultBaseUrl;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    public SentEmail sendWelcomeEmail(User user, String baseUrl) {
        String base = normalizeBaseUrl(baseUrl);
        String loginUrl = base + "/login";
        String firstName = (user.getPerson() != null && user.getFirstName() != null)
                ? user.getFirstName()
                : user.getUsername();

        String subject = "𝄞 ¡Bienvenido/a a Harmony, @" + user.getUsername() + "! Tu espacio musical ya está listo";
        String html = """
                <div style="background:#080808;color:#f8f8ff;font-family:'Segoe UI',Arial,sans-serif;padding:28px;border-radius:10px;border:1px solid #8b7324;max-width:580px;margin:0 auto;">
                  <div style="border-bottom:1px solid #51431a;padding-bottom:14px;margin-bottom:20px;">
                    <span style="color:#d4af37;font-family:Georgia,serif;font-size:24px;letter-spacing:2px;font-weight:bold;">𝄞 HARMONY</span>
                  </div>
                  <h2 style="color:#d4af37;font-family:Georgia,serif;margin:0 0 12px;">¡Hola, %s (@%s)!</h2>
                  <p style="color:#e2e8f0;line-height:1.6;margin:0 0 16px;">
                    Te damos la bienvenida a <strong>Harmony</strong>, la comunidad colaborativa para músicos y bandas.
                  </p>
                  <p style="color:#cccccc;line-height:1.6;margin:0 0 10px;">Tu cuenta ya está activa. Desde hoy podés:</p>
                  <ul style="color:#e2e8f0;line-height:1.8;padding-left:20px;margin:0 0 24px;">
                    <li>🎵 <strong>Compartir tus demos y canciones</strong> (desde YouTube, SoundCloud, Spotify o audio directo).</li>
                    <li>🎸 <strong>Crear tu propia banda</strong> o postularte para sumarte a otros proyectos.</li>
                    <li>🎙️ <strong>Reservar salas de ensayo y estudios</strong> de grabación por hora.</li>
                    <li>💼 <strong>Postularte en la Bolsa de Trabajo</strong> para sesiones, fechas en vivo y clases.</li>
                  </ul>
                  <div style="text-align:center;margin:26px 0 18px;">
                    <a href="%s" style="display:inline-block;background:#d4af37;color:#080808;text-decoration:none;font-weight:bold;padding:12px 26px;border-radius:6px;">Ingresar a Harmony →</a>
                  </div>
                  <p style="color:#888888;font-size:12px;border-top:1px solid #2c2514;padding-top:14px;margin:20px 0 0;">
                    Este correo fue enviado automáticamente a %s tras crear tu cuenta en Harmony.
                  </p>
                </div>
                """.formatted(esc(firstName), esc(user.getUsername()), esc(loginUrl), esc(user.getEmail()));

        return deliverAndStore(user.getEmail(), user.getUsername(), TYPE_WELCOME, subject, html, "/login", "Ingresar a Harmony →");
    }

    public SentEmail sendPasswordResetEmail(User user, String token, String baseUrl) {
        String base = normalizeBaseUrl(baseUrl);
        String relativeResetUrl = "/forgot-password/reset?token=" + token;
        String fullResetUrl = base + relativeResetUrl;

        String subject = "𝄞 Harmony · Solicitud para restablecer tu contraseña";
        String html = """
                <div style="background:#080808;color:#f8f8ff;font-family:'Segoe UI',Arial,sans-serif;padding:28px;border-radius:10px;border:1px solid #8b7324;max-width:580px;margin:0 auto;">
                  <div style="border-bottom:1px solid #51431a;padding-bottom:14px;margin-bottom:20px;">
                    <span style="color:#d4af37;font-family:Georgia,serif;font-size:24px;letter-spacing:2px;font-weight:bold;">𝄞 HARMONY</span>
                  </div>
                  <h2 style="color:#d4af37;font-family:Georgia,serif;margin:0 0 12px;">Hola, @%s:</h2>
                  <p style="color:#e2e8f0;line-height:1.6;margin:0 0 16px;">
                    Recibimos una solicitud para cambiar la contraseña asociada a este correo (<strong>%s</strong>).
                  </p>
                  <p style="color:#cccccc;line-height:1.6;margin:0 0 22px;">
                    Hacé clic en el siguiente enlace seguro (válido por <strong>30 minutos</strong> y de <strong>un solo uso</strong>) para elegir tu nueva contraseña:
                  </p>
                  <div style="text-align:center;margin:26px 0;">
                    <a href="%s" style="display:inline-block;background:#d4af37;color:#080808;text-decoration:none;font-weight:bold;padding:12px 26px;border-radius:6px;">Cambiar mi contraseña →</a>
                  </div>
                  <p style="color:#999999;font-size:12.5px;line-height:1.5;word-break:break-all;margin:0 0 16px;">
                    Si el botón no abre, copiá y pegá este enlace en tu navegador:<br>
                    <a href="%s" style="color:#d4af37;">%s</a>
                  </p>
                  <p style="color:#888888;font-size:12px;font-style:italic;border-top:1px solid #2c2514;padding-top:14px;margin:18px 0 0;">
                    Si vos no pediste este cambio, podés ignorar este mensaje y tu contraseña seguirá siendo la misma.
                  </p>
                </div>
                """.formatted(esc(user.getUsername()), esc(user.getEmail()), esc(fullResetUrl), esc(fullResetUrl), esc(fullResetUrl));

        return deliverAndStore(user.getEmail(), user.getUsername(), TYPE_PASSWORD_RESET, subject, html, relativeResetUrl, "Cambiar mi contraseña →");
    }

    private SentEmail deliverAndStore(String recipientEmail,
                                      String recipientUsername,
                                      String type,
                                      String subject,
                                      String htmlBody,
                                      String actionUrl,
                                      String actionLabel) {
        SentEmail email = new SentEmail(
                recipientEmail,
                recipientUsername,
                type,
                subject,
                htmlBody,
                actionUrl,
                actionLabel,
                STATUS_SAVED_LOCAL
        );
        em.persist(email);
        em.flush();

        if (canAttemptSmtp(recipientEmail)) {
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            if (sender != null) {
                try {
                    MimeMessage mime = sender.createMimeMessage();
                    MimeMessageHelper helper = new MimeMessageHelper(mime, "UTF-8");
                    helper.setFrom(smtpUsername);
                    helper.setTo(recipientEmail);
                    helper.setSubject(subject);
                    helper.setText(htmlBody, true);
                    sender.send(mime);
                    email.setDeliveryStatus(STATUS_SENT_SMTP);
                } catch (Exception ignored) {
                    // Si no hay internet o las credenciales SMTP fallan, queda guardado en la bandeja local /mailbox
                }
            }
        }
        return email;
    }

    private boolean canAttemptSmtp(String recipientEmail) {
        if (smtpUsername == null || smtpUsername.isBlank() || smtpPassword == null || smtpPassword.isBlank()) {
            return false;
        }
        if (recipientEmail == null) return false;
        String lower = recipientEmail.trim().toLowerCase(Locale.ROOT);
        return !lower.endsWith(".test") && !lower.endsWith(".invalid") && !lower.endsWith(".local");
    }

    @Transactional(readOnly = true)
    public List<SentEmail> listEmails(String recipientFilter) {
        String filter = recipientFilter == null ? "" : recipientFilter.trim().toLowerCase(Locale.ROOT);
        if (filter.isEmpty()) {
            return em.createQuery(
                    "select e from SentEmail e where e.deleted=false order by e.createdAt desc, e.id desc",
                    SentEmail.class
            ).setMaxResults(50).getResultList();
        }
        return em.createQuery(
                "select e from SentEmail e where e.deleted=false and lower(e.recipientEmail) like :f order by e.createdAt desc, e.id desc",
                SentEmail.class
        ).setParameter("f", "%" + filter + "%").setMaxResults(50).getResultList();
    }

    @Transactional(readOnly = true)
    public Optional<SentEmail> findById(Long id) {
        if (id == null) return Optional.empty();
        SentEmail found = em.find(SentEmail.class, id);
        return (found != null && !found.isDeleted()) ? Optional.of(found) : Optional.empty();
    }

    public boolean isSmtpConfigured() {
        return smtpUsername != null && !smtpUsername.isBlank() && smtpPassword != null && !smtpPassword.isBlank();
    }

    private String normalizeBaseUrl(String baseUrl) {
        String raw = (baseUrl == null || baseUrl.isBlank()) ? defaultBaseUrl : baseUrl.trim();
        return raw.endsWith("/") ? raw.substring(0, raw.length() - 1) : raw;
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
