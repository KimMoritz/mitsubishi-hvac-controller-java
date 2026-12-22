package se.kimmoritz.hvac.controller.web;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import se.kimmoritz.hvac.controller.model.AppUser;
import se.kimmoritz.hvac.controller.repository.AppUserRepository;
import se.kimmoritz.hvac.controller.web.form.RegisterForm;
import se.kimmoritz.hvac.controller.web.form.ResetPasswordForm;

import java.security.Principal;

@Controller
public class AuthController {
    private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/login")
    public String login(Principal principal, Model model) {
        if (principal != null) {
            return "redirect:/settings";
        }
        model.addAttribute("title", "Log In");
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("title", "Register User");
        model.addAttribute("registerForm", new RegisterForm());
        return "register";
    }

    @PostMapping("/register")
    @Transactional
    public String register(
            @Valid @ModelAttribute("registerForm") RegisterForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }
        if (form.getUsername() != null && userRepository.existsByUsernameIgnoreCase(form.getUsername().trim())) {
            bindingResult.rejectValue("username", "username.taken", "That username is already taken");
        }
        if (form.getEmail() != null && userRepository.existsByEmailIgnoreCase(form.getEmail().trim())) {
            bindingResult.rejectValue("email", "email.taken", "That email is already registered");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("title", "Register User");
            return "register";
        }

        AppUser user = new AppUser(
                form.getUsername().trim(),
                form.getEmail().trim().toLowerCase(),
                passwordEncoder.encode(form.getPassword()),
                "USER",
                false
        );
        userRepository.save(user);
        LOG.info("AUDIT actor={} action=REGISTER_USER newEmail={}", principal.getName(), user.getEmail());

        redirectAttributes.addFlashAttribute("successMessage", "User account created for " + user.getEmail() + ".");
        return "redirect:/settings";
    }

    @GetMapping("/reset-password")
    public String resetPasswordForm(Model model) {
        model.addAttribute("title", "Reset Password");
        model.addAttribute("resetPasswordForm", new ResetPasswordForm());
        return "reset-password";
    }

    @PostMapping("/reset-password")
    @Transactional
    public String resetPassword(
            @Valid @ModelAttribute("resetPasswordForm") ResetPasswordForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        AppUser user = userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));

        if (form.getCurrentPassword() != null && !passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            bindingResult.rejectValue("currentPassword", "password.incorrect", "Current password is incorrect");
        }
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("title", "Reset Password");
            return "reset-password";
        }

        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setMustChangePassword(false);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
        LOG.info("AUDIT actor={} action=PASSWORD_CHANGED", user.getEmail());

        redirectAttributes.addFlashAttribute("successMessage", "Password updated.");
        return "redirect:/settings";
    }
}
