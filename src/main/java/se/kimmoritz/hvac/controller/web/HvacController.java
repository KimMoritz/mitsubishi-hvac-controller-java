package se.kimmoritz.hvac.controller.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import se.kimmoritz.hvac.controller.model.HvacSetting;
import se.kimmoritz.hvac.controller.service.HvacService;
import se.kimmoritz.hvac.controller.web.form.HvacSettingsForm;

import java.security.Principal;

@Controller
public class HvacController {

    private final HvacService hvacService;

    public HvacController(HvacService hvacService) {
        this.hvacService = hvacService;
    }

    @GetMapping({"/", "/home"})
    public String home(Model model) {
        model.addAttribute("title", "Home");
        return "home";
    }

    @GetMapping("/settings")
    public String settings(Model model) {
        HvacSetting active = hvacService.getActiveSetting();
        HvacSettingsForm form = new HvacSettingsForm();
        form.setTemp(active.getTemp());
        form.setFanMode(active.getFanMode());
        form.setClimateMode(active.getClimateMode());
        form.setVanneHorizontalMode(active.getVanneHorizontalMode());
        form.setVanneVerticalMode(active.getVanneVerticalMode());

        populateSettingsModel(model, form, hvacService.isPowerOn());
        return "settings";
    }

    @PostMapping("/settings")
    public String applySettings(
            @Valid @ModelAttribute("settingsForm") HvacSettingsForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            populateSettingsModel(model, form, hvacService.isPowerOn());
            return "settings";
        }
        try {
            hvacService.applySettings(
                    form.getTemp(),
                    form.getFanMode(),
                    form.getClimateMode(),
                    form.getVanneHorizontalMode(),
                    form.getVanneVerticalMode(),
                    principal.getName()
            );
            redirectAttributes.addFlashAttribute("successMessage", "Settings sent to HVAC.");
            return "redirect:/settings";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateSettingsModel(model, form, hvacService.isPowerOn());
            return "settings";
        }
    }

    @PostMapping("/power")
    public String togglePower(Principal principal, RedirectAttributes redirectAttributes) {
        boolean powerOn = hvacService.togglePower(principal.getName());
        redirectAttributes.addFlashAttribute("successMessage", powerOn ? "Turned on." : "Turned off.");
        return "redirect:/settings";
    }

    private void populateSettingsModel(Model model, HvacSettingsForm form, boolean powerOn) {
        model.addAttribute("title", "Settings");
        model.addAttribute("settingsForm", form);
        model.addAttribute("powerOn", powerOn);
        model.addAttribute("temps", hvacService.allowedTemps());
        model.addAttribute("fanModes", hvacService.allowedFanModes());
        model.addAttribute("climateModes", hvacService.allowedClimateModes());
        model.addAttribute("vanneHorizontalModes", hvacService.allowedHorizontalModes());
        model.addAttribute("vanneVerticalModes", hvacService.allowedVerticalModes());
    }
}
