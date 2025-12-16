package uim.fei.stuba.sk.jsf.bean;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import lombok.Getter;
import lombok.Setter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.io.Serializable;

@Named("securityBean")
@Component
@SessionScoped
@Getter @Setter
public class SecurityBean implements Serializable {

    public boolean isAuthenticated() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() &&
                !"anonymousUser".equals(auth.getName());
    }

    public String getUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            return auth.getName();
        }
        return null;
    }

    public String logout() {
        try {
            // Invalidate JSF session
            FacesContext.getCurrentInstance()
                    .getExternalContext()
                    .invalidateSession();

            // Clear Spring Security context
            SecurityContextHolder.clearContext();

            // Redirect to MVC login endpoint using external redirect
            FacesContext.getCurrentInstance()
                    .getExternalContext()
                    .redirect("/login?logout");

            return null; // Important - return null after redirect
        } catch (Exception e) {
            try {
                FacesContext.getCurrentInstance()
                        .getExternalContext()
                        .redirect("/login");
                return null;
            } catch (Exception ex) {
                return null;
            }
        }
    }

}
