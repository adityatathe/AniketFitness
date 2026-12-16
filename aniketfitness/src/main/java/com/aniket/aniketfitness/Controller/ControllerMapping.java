package com.aniket.aniketfitness.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the React authentication application entry point. */
@Controller
public class ControllerMapping {

    @GetMapping({
        "/",
        "/login",
        "/register",
        "/signup",
        "/verify",
        "/welcome",
        "/complete-profile",
        "/client/watch/{shareId}",
        "/trainer/dashboard",
        "/trainer/clients",
        "/trainer/exercise-library",
        "/trainer/workout-builder",
        "/trainer/workout-schedule",
        "/trainer/attendance",
        "/trainer/analytics"
    })
    public String authenticationApp() {
        return "forward:/index.html";
    }
}
