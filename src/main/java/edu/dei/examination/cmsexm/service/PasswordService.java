package edu.dei.examination.cmsexm.service;



import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.dei.examination.cmsexm.model.PasswordResetToken;
import edu.dei.examination.cmsexm.model.User;
import edu.dei.examination.cmsexm.repository.PasswordResetTokenRepository;
import edu.dei.examination.cmsexm.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.UUID;



@Service
public class PasswordService {

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private PasswordResetTokenRepository tokenRepo;

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private PasswordResetTokenRepository tokenRepository;

   
    
    @Value("${app.frontend-url}")
    private String frontendUrl;

    // =========================
    // 📧 SEND RESET LINK
    // =========================
    @Transactional
    public void sendResetLink(String email) {

        User user = userRepo.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        // Remove previous reset token for this user
        tokenRepo.deleteByUser_Id(user.getId());
        tokenRepo.flush();

        String token = UUID.randomUUID().toString();

        PasswordResetToken prt = new PasswordResetToken();
        prt.setToken(token);
        prt.setUser(user);
        prt.setExpiryDate(LocalDateTime.now().plusMinutes(30));

        tokenRepo.saveAndFlush(prt);

        String link = frontendUrl
                + "/auth/reset-password?token=" + token;

        sendEmail(email, link);
    }    // =========================
    // 🔐 RESET PASSWORD
    // =========================
    public void resetPassword(String token, String newPassword) {

        PasswordResetToken prt = tokenRepo.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid token"));

        if (prt.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Token expired");
        }

        User user = prt.getUser();

        user.setPassword(passwordEncoder.encode(newPassword));
       

        userRepo.save(user);

        // 🔥 delete token after use
        tokenRepo.delete(prt);
    }

    // =========================
    // 📧 EMAIL
    // =========================
    private void sendEmail(String to, String link) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(to);
        message.setSubject("Reset Your Password");

        message.setText(
                "Dear User,\n\n" +
                "Click the link below to reset your password:\n\n" +
                link + "\n\n" +
                "This link will expire in 30 minutes.\n\n" +
                "Regards,\nAdmin"
        );

        mailSender.send(message);
    }
    
    @Transactional
    public void sendWelcomeEmail(
            String email,
            String username,
            String name) {

        String token = generatePasswordResetToken(email);

//        String resetLink =
//            frontendUrl + "/reset-password?token=" + token;
        
        String resetLink = frontendUrl
                + "/auth/reset-password?token=" + token;

     // Email content
        String subject =
                "Your PhD Portal Account Details - DEI";

        String message =
                "Dear " + name + ",\n\n"
                + "Your account has been successfully created "
                + "on the PhD Registration Portal of "
                + "Dayalbagh Educational Institute.\n\n"

                + "Your login details are:\n\n"

                + "Username: " + username + "\n\n"

                + "To activate your account and set your password, "
                + "please click the following link:\n\n"

                + resetLink + "\n\n"

                + "This link is valid for 30 minutes and can be "
                + "used only once.\n\n"

                + "Please keep your username safe.\n\n"

                + "Regards,\n"
                + "PhD Portal Administration\n"
                + "Dayalbagh Educational Institute";


        // Send email
        SimpleMailMessage mail =
                new SimpleMailMessage();

        mail.setTo(email);
        mail.setSubject(subject);
        mail.setText(message);

        mailSender.send(mail);
    }
    
   

    @Transactional
    public String generatePasswordResetToken(String email) {

        User user = userRepo.findByEmail(email)
                .orElseThrow(() ->
                    new RuntimeException("User not found"));

        // Remove previous reset tokens
        tokenRepository.deleteByUser_Id(user.getId());

        // Generate secure random token
        String token = UUID.randomUUID().toString();

        PasswordResetToken resetToken =
                new PasswordResetToken();

        resetToken.setToken(token);
        resetToken.setUser(user);

        // Link valid for 30 minutes
        resetToken.setExpiryDate(
            LocalDateTime.now().plusMinutes(30)
        );

        tokenRepository.save(resetToken);

        return token;
    }
}