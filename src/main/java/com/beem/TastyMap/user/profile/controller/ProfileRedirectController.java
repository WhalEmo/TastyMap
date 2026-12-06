package com.beem.TastyMap.user.profile.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class ProfileRedirectController {

    @Value("${app.base-url.web}")
    private String webBaseUrl;

    @GetMapping("/profile/{username}")
    public String redirectToProfile(@PathVariable String username) {
        return "redirect:" + webBaseUrl + "/#profile/" + username;
    }
}