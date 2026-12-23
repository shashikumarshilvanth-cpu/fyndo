package in.fyndo.report;

import in.fyndo.catalog.Category;
import in.fyndo.catalog.Location;
import in.fyndo.user.AppUser;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "found_items")
@DiscriminatorValue("FOUND")
public class FoundItem extends ItemReport {
    protected FoundItem() { }
    public FoundItem(AppUser reporter, Category category, Location location, String title, String description,
                     String identifyingDetails, String imageUrl, Instant occurredAt, String itemStatus) {
        super(reporter, category, location, title, description, identifyingDetails, imageUrl, occurredAt, itemStatus);
    }
}
