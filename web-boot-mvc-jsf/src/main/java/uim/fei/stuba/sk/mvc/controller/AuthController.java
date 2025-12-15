package uim.fei.stuba.sk.mvc.controller;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import uim.fei.stuba.sk.dto.RegistrationDto;
import uim.fei.stuba.sk.model.UserEntity;
import uim.fei.stuba.sk.service.UserService;

@Controller
@RequestMapping("/mvc")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "mvc/login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("user", new RegistrationDto());
        return "mvc/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("user") RegistrationDto user,
                           BindingResult result,
                           Model model) {

        UserEntity existingUserEmail = userService.findByEmail(user.getEmail());
        if (existingUserEmail != null) {
            result.rejectValue("email", "duplicate", "Email is already in use");
        }

        UserEntity existingUserUsername = userService.findByUsername(user.getUsername());
        if (existingUserUsername != null) {
            result.rejectValue("username", "duplicate", "Username is already taken");
        }

        if (result.hasErrors()) {
            model.addAttribute("user", user);
            return "mvc/register";
        }

        userService.saveUser(user);
        return "redirect:/mvc/login?success";
    }
}
