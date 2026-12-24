package in.fyndo.report;

import in.fyndo.catalog.Category;
import in.fyndo.catalog.Location;
import in.fyndo.user.AppUser;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "found_items")
@DiscriminatorValue("FOUND")
public class FoundItem extends ItemReport {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FoundVisibility visibility = FoundVisibility.PRIVATE;

    protected FoundItem() { }
    public FoundItem(AppUser reporter, Category category, Location location, String title, String description,
                     String identifyingDetails, String imageUrl, Instant occurredAt, String itemStatus) {
        super(reporter, category, location, title, description, identifyingDetails, imageUrl, occurredAt, itemStatus);
    }

    public FoundVisibility getVisibility() { return visibility; }
}
