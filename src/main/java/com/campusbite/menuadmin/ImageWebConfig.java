package com.campusbite.menuadmin;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * M4 Menu & Stock Management (owner: Pasha).
 * Tells Spring MVC to serve the files in the upload folder at the URL /images/**,
 * e.g. uploads/3f2a.png becomes http://localhost:8080/images/3f2a.png.
 * (SecurityConfig already lets everybody open /images/**.)
 */
@Configuration
public class ImageWebConfig implements WebMvcConfigurer {

    private final ImageStorage imageStorage;

    /** Uses the same folder as ImageStorage. */
    public ImageWebConfig(ImageStorage imageStorage) {
        this.imageStorage = imageStorage;
    }

    /**
     * "file:..." means a folder on the disk (not inside the JAR). The location MUST end with
     * "/": toUri() only adds it when the folder already exists, so we make sure ourselves
     * (on a fresh computer the uploads folder is created only with the first photo).
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = imageStorage.getFolder().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/images/**").addResourceLocations(location);
    }
}
