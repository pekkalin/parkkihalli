package com.parkinggarage.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Client-side routes have no file behind them, so opening one directly — or reloading it —
 * has to return the single page instead of a 404.
 *
 * <p>The routes are listed rather than matched with a catch-all on purpose: a catch-all would
 * also swallow unknown {@code /api} paths and turn their 404 into an HTML page.
 */
@Configuration
public class SpaRoutingConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/admin").setViewName("forward:/index.html");
        registry.addViewController("/login").setViewName("forward:/index.html");
    }
}
