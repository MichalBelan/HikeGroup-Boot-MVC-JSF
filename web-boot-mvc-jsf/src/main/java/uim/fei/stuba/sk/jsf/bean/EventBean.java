package uim.fei.stuba.sk.jsf.bean;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import lombok.Getter;
import lombok.Setter;
import org.primefaces.event.data.PageEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import uim.fei.stuba.sk.dto.EventDto;
import uim.fei.stuba.sk.model.UserEntity;
import uim.fei.stuba.sk.security.SecurityUtil;
import uim.fei.stuba.sk.service.EventService;
import uim.fei.stuba.sk.service.UserService;

import java.io.Serializable;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Named
@Component
@ViewScoped
@Getter @Setter
public class EventBean implements Serializable {

    @Autowired
    private EventService eventService;
    @Autowired
    private UserService userService;

    private EventDto event = new EventDto();
    private List<EventDto> events = new ArrayList<>();
    private UserEntity user = new UserEntity();

    private Long clubId;

    // Pagination
    private int currentPage = 0;
    private int pageSize = 2;
    private int totalPages = 0;
    private long totalItems = 0;
    private boolean hasNext = false;
    private boolean hasPrevious = false;

    // Elevation data
    private Double maxElevation;
    private List<Double> elevationList = new ArrayList<>();

    @PostConstruct
    public void init() {
        loadUser();

        Map<String, String> params = FacesContext.getCurrentInstance()
                .getExternalContext().getRequestParameterMap();

        String eventIdParam = params.get("eventId");
        String clubIdParam = params.get("clubId");
        String pageParam = params.get("page");

        if (pageParam != null && !pageParam.isBlank()) {
            try { currentPage = Integer.parseInt(pageParam); }
            catch (NumberFormatException ignored) { currentPage = 0; }
        }

        if (clubIdParam != null && !clubIdParam.isBlank()) {
            try { clubId = Long.parseLong(clubIdParam); }
            catch (NumberFormatException ignored) { clubId = null; }
        }

        if (eventIdParam != null && !eventIdParam.isBlank()) {
            try {
                Long eventId = Long.parseLong(eventIdParam);
                loadEventDetail(eventId);
            } catch (NumberFormatException e) {
                addMessage(FacesMessage.SEVERITY_ERROR, "Invalid event ID");
            }
        } else {
            loadEvents();
        }
    }

    // PrimeFaces paginator event
    public void onPageChange(PageEvent e) {
        this.currentPage = e.getPage(); // 0-based
        loadEvents();
    }

    public String goToEditEvent(Long eventId) {
        return "/events-edit.xhtml?faces-redirect=true&eventId=" + eventId;
    }

    public String createEvent() {
        try {
            if (clubId == null) {
                addMessage(FacesMessage.SEVERITY_ERROR, "Club ID is required");
                return null;
            }

            // basic validation
            if (isBlank(event.getName())) { addMessage(FacesMessage.SEVERITY_ERROR, "Event name is required"); return null; }
            if (isBlank(event.getType())) { addMessage(FacesMessage.SEVERITY_ERROR, "Event type is required"); return null; }
            if (event.getStartTime() == null) { addMessage(FacesMessage.SEVERITY_ERROR, "Start time is required"); return null; }
            if (event.getEndTime() == null) { addMessage(FacesMessage.SEVERITY_ERROR, "End time is required"); return null; }
            if (isBlank(event.getPhotoUrl())) { addMessage(FacesMessage.SEVERITY_ERROR, "Photo URL is required"); return null; }

            eventService.createEvent(clubId, event);
            addMessage(FacesMessage.SEVERITY_INFO, "Event created successfully");

            // Pozor: ty máš Clubs už MVC/Thymeleaf. Toto je len návrat na JSF detail klubu,
            // ak chceš ísť na MVC detail, musíš redirectnúť na /clubs/{id}.
            return "/events-list.xhtml?faces-redirect=true&success=1";

        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Error creating event: " + e.getMessage());
            return null;
        }
    }

    public String updateEvent() {
        try {
            if (event.getId() == null) {
                addMessage(FacesMessage.SEVERITY_ERROR, "Event ID is required");
                return null;
            }

            if (isBlank(event.getName())) { addMessage(FacesMessage.SEVERITY_ERROR, "Event name is required"); return null; }
            if (isBlank(event.getType())) { addMessage(FacesMessage.SEVERITY_ERROR, "Event type is required"); return null; }
            if (event.getStartTime() == null) { addMessage(FacesMessage.SEVERITY_ERROR, "Start time is required"); return null; }
            if (event.getEndTime() == null) { addMessage(FacesMessage.SEVERITY_ERROR, "End time is required"); return null; }
            if (isBlank(event.getPhotoUrl())) { addMessage(FacesMessage.SEVERITY_ERROR, "Photo URL is required"); return null; }

            EventDto original = eventService.findByEventId(event.getId());
            event.setClub(original.getClub());

            eventService.updateEvent(event);
            addMessage(FacesMessage.SEVERITY_INFO, "Event updated successfully");

            return "/events-detail.xhtml?faces-redirect=true&eventId=" + event.getId();

        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Error updating event: " + e.getMessage());
            return null;
        }
    }

    public String deleteEvent() {
        try {
            if (event.getId() == null) {
                addMessage(FacesMessage.SEVERITY_ERROR, "Event ID is required");
                return null;
            }

            eventService.deleteEvent(event.getId());
            addMessage(FacesMessage.SEVERITY_INFO, "Event deleted successfully");
            return "/events-list.xhtml?faces-redirect=true&deleted=1";

        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Error deleting event: " + e.getMessage());
            return null;
        }
    }

    private void loadUser() {
        String username = SecurityUtil.getSessionUser();
        user = (username != null) ? userService.findByUsername(username) : new UserEntity();
        if (user == null) user = new UserEntity();
    }

    private void loadEvents() {
        var eventsPage = eventService.findAllEvents(currentPage, pageSize);
        events = eventsPage.getContent();
        totalPages = eventsPage.getTotalPages();
        totalItems = eventsPage.getTotalElements();
        hasNext = eventsPage.hasNext();
        hasPrevious = eventsPage.hasPrevious();
    }

    private void loadEventDetail(Long eventId) {
        try {
            event = eventService.findByEventId(eventId);
            calculateElevationData();
        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Event not found");
            event = new EventDto();
        }
    }

    private void calculateElevationData() {
        maxElevation = null;
        elevationList.clear();

        String elevationData = event.getElevationData();
        if (elevationData == null || elevationData.isBlank()) return;

        try {
            String[] elevations = elevationData.split(",");
            double max = 0;

            for (String s : elevations) {
                try {
                    double val = Double.parseDouble(s.trim());
                    elevationList.add(val);
                    if (val > max) max = val;
                } catch (NumberFormatException ignored) {}
            }

            if (max > 0) maxElevation = max;
        } catch (Exception ignored) {}
    }

    public String formatDateTime(LocalDateTime dt) {
        if (dt == null) return "";
        return dt.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
    }

    public String formatDate(LocalDateTime dt) {
        if (dt == null) return "";
        return dt.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
    }

    public Double getElevationPercentage(Double elevation) {
        if (elevation == null || maxElevation == null || maxElevation == 0) return 0.0;
        return (elevation / maxElevation) * 100;
    }

    public boolean isOwner(EventDto dto) {
        if (user == null || user.getId() == null || dto == null) return false;
        if (dto.getClub() == null || dto.getClub().getCreatedBy() == null) return false;
        if (dto.getClub().getCreatedBy().getId() == null) return false;
        return user.getId().equals(dto.getClub().getCreatedBy().getId());
    }

    public boolean hasEvents() {
        return events != null && !events.isEmpty();
    }

    public boolean hasElevationData() {
        return elevationList != null && !elevationList.isEmpty() && maxElevation != null && maxElevation > 0;
    }

    public String getFormattedStartTime() {
        if (event.getStartTime() == null) return "";
        return event.getStartTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
    }

    public void setFormattedStartTime(String s) {
        if (s != null && !s.isBlank()) {
            event.setStartTime(LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        }
    }

    public String getFormattedEndTime() {
        if (event.getEndTime() == null) return "";
        return event.getEndTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
    }

    public void setFormattedEndTime(String s) {
        if (s != null && !s.isBlank()) {
            event.setEndTime(LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        }
    }

    private void addMessage(FacesMessage.Severity sev, String summary) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(sev, summary, null));
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
