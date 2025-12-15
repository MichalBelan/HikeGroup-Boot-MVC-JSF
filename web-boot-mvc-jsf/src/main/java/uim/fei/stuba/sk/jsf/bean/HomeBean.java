package uim.fei.stuba.sk.jsf.bean;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Named("homeBean")
@RequestScoped
public class HomeBean {

    @Inject
    private SecurityBean securityBean;

    private String searchQuery = "";

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String searchQuery) {
        this.searchQuery = searchQuery;
    }

    public String startHiking() {
        if (securityBean.isAuthenticated()) {
            return "/jsf/clubs-list?faces-redirect=true";
        } else {
            return "/mvc/login?faces-redirect=true";
        }
    }

    public String search() {
        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            String encoded = URLEncoder.encode(searchQuery.trim(), StandardCharsets.UTF_8);
            return "/search?faces-redirect=true&search=" + encoded;
        }
        return null;
    }
}

