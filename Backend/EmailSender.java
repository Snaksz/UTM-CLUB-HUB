import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.ServletContext;

import java.util.Properties;

public class EmailSender {
    public static void sendEmail(String recipient, String subject, String body)
            throws MessagingException {
        // email ID of Sender.
        String sender = "do-not-reply@utmclubhub";

        // using host as localhost
        String host = "127.0.0.1";

        // Getting system properties
        Properties properties = System.getProperties();

        // Setting up mail server
        properties.setProperty("mail.smtp.host", host);

        // creating session object to get properties
        Session session = Session.getDefaultInstance(properties);

        // MimeMessage object.
        MimeMessage message = new MimeMessage(session);

        // Set From Field: adding senders email to from field.
        message.setFrom(new InternetAddress(sender));

        // Set To Field: adding recipient's email to from field.
        message.addRecipient(Message.RecipientType.TO, new InternetAddress(recipient));

        // Set Subject: subject of the email
        message.setSubject(subject);

        // set body of the email.
        message.setText(body);

        // Send email.
        Transport.send(message);
    }
}

