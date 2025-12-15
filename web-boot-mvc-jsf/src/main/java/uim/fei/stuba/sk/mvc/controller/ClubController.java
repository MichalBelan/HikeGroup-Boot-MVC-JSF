package uim.fei.stuba.sk.mvc.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import uim.fei.stuba.sk.dto.ClubDto;
import uim.fei.stuba.sk.dto.EventDto;
import uim.fei.stuba.sk.model.Club;
import uim.fei.stuba.sk.model.UserEntity;
import uim.fei.stuba.sk.security.SecurityUtil;
import uim.fei.stuba.sk.service.ClubService;
import uim.fei.stuba.sk.service.EventService;
import uim.fei.stuba.sk.service.UserService;

import java.util.List;

@Controller
@RequestMapping("/mvc/clubs")
public class ClubController {

    private final ClubService clubService;
    private final UserService userService;

    @Autowired
    public ClubController(ClubService clubService, UserService userService) {
        this.clubService = clubService;
        this.userService = userService;
    }

    @GetMapping
    public String listClubs(Model model,
                            @RequestParam(defaultValue = "0") int page) {

        UserEntity user = resolveCurrentUser();
        Page<ClubDto> clubsPage = clubService.findAllClubs(page, 3);

        model.addAttribute("user", user);
        model.addAttribute("clubs", clubsPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", clubsPage.getTotalPages());
        model.addAttribute("totalItems", clubsPage.getTotalElements());
        model.addAttribute("hasNext", clubsPage.hasNext());
        model.addAttribute("hasPrevious", clubsPage.hasPrevious());

        return "clubs-list";
    }

    @GetMapping("/{clubId}")
    public String clubDetail(@PathVariable("clubId") long clubId,
                             Model model) {

        UserEntity user = resolveCurrentUser();
        ClubDto clubDto = clubService.findClubById(clubId);

        model.addAttribute("user", user);
        model.addAttribute("club", clubDto);

        // Eventy riešiš cez JSF + PrimeFaces, takže tu ich už NENAŤAHUJ.
        // V clubs-detail.html budeš linkovať na /jsf/... stránky pre events.

        return "clubs-detail";
    }

    @GetMapping("/new")
    public String createClubForm(Model model) {
        model.addAttribute("club", new Club());
        return "clubs-create";
    }

    @PostMapping("/new")
    public String saveClub(@Valid @ModelAttribute("club") ClubDto clubDto,
                           BindingResult result,
                           Model model) {

        if (result.hasErrors()) {
            model.addAttribute("club", clubDto);
            return "clubs-create";
        }

        clubService.saveClub(clubDto);
        return "redirect:/mvc/clubs";
    }

    @GetMapping("/{clubId}/edit")
    public String editClubForm(@PathVariable("clubId") Long clubId, Model model) {
        ClubDto club = clubService.findClubById(clubId);
        model.addAttribute("club", club);
        return "clubs-edit";
    }

    @PostMapping("/{clubId}/edit")
    public String updateClub(@PathVariable("clubId") Long clubId,
                             @Valid @ModelAttribute("club") ClubDto club,
                             BindingResult result,
                             Model model) {

        if (result.hasErrors()) {
            model.addAttribute("club", club);
            return "clubs-edit";
        }

        club.setId(clubId);
        clubService.updateClub(club);
        return "redirect:/mvc/clubs";
    }

    @GetMapping("/{clubId}/delete")
    public String deleteClub(@PathVariable("clubId") Long clubId) {
        clubService.delete(clubId);
        return "redirect:/mvc/clubs";
    }

    @GetMapping("/search")
    public String searchClub(@RequestParam("query") String query, Model model) {
        UserEntity user = resolveCurrentUser();
        List<ClubDto> clubs = clubService.searchClubs(query);

        model.addAttribute("user", user);
        model.addAttribute("clubs", clubs);

        // Pozor: v search režime nemáš stránkovanie atributy.
        // Buď ich v template ošetri, alebo doplň defaulty.

        return "clubs-list";
    }

    private UserEntity resolveCurrentUser() {
        String username = SecurityUtil.getSessionUser();
        if (username == null) {
            return new UserEntity(); // prázdny objekt ako doteraz
        }
        UserEntity user = userService.findByUsername(username);
        return user != null ? user : new UserEntity();
    }
}

