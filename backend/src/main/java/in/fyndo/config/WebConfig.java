package in.fyndo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final Path storagePath;
    public WebConfig(@Value("${fyndo.storage.location}") String storageLocation) { this.storagePath = Path.of(storageLocation).toAbsolutePath().normalize(); }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String uri = storagePath.toUri().toString();
        registry.addResourceHandler("/uploads/**").addResourceLocations(uri.endsWith("/") ? uri : uri + "/");
    }
}
