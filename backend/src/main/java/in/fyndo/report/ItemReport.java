package in.fyndo.report;

import in.fyndo.catalog.Category;
import in.fyndo.catalog.Location;
import in.fyndo.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "item_reports")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "kind", discriminatorType = DiscriminatorType.STRING, length = 10)
public abstract class ItemReport {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private AppUser reporter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    @Column(nullable = false, length = 70)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "identifying_details", length = 500)
    private String identifyingDetails;

    @Column(length = 80)
    private String color;

    @Column(length = 120)
    private String brand;

    @Column(length = 140)
    private String landmark;

    @Column(name = "distinctive_characteristics", length = 1000)
    private String distinctiveCharacteristics;

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    @Column(name = "time_provided", nullable = false)
    private boolean timeProvided;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "item_status", length = 80)
    private String itemStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportStatus status = ReportStatus.OPEN;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ItemReport() { }

    protected ItemReport(AppUser reporter, Category category, Location location, String title, String description,
                         String identifyingDetails, String imageUrl, Instant occurredAt, String itemStatus) {
        this.id = UUID.randomUUID();
        this.reporter = reporter;
        this.category = category;
        this.location = location;
        this.title = title;
        this.description = description;
        this.identifyingDetails = identifyingDetails;
        this.imageUrl = imageUrl;
        this.occurredAt = occurredAt;
        this.itemStatus = itemStatus;
        this.status = ReportStatus.OPEN;
    }

    public void update(Category category, Location location, String title, String description, String identifyingDetails,
                       String imageUrl, Instant occurredAt, String itemStatus) {
        this.category = category;
        this.location = location;
        this.title = title;
        this.description = description;
        this.identifyingDetails = identifyingDetails;
        if (imageUrl != null && !imageUrl.isBlank()) this.imageUrl = imageUrl;
        this.occurredAt = occurredAt;
        this.itemStatus = itemStatus;
    }

    public void setMatchingDetails(String color, String brand, String landmark, String distinctiveCharacteristics,
                                   Double latitude, Double longitude) {
        this.color = clean(color);
        this.brand = clean(brand);
        this.landmark = clean(landmark);
        this.distinctiveCharacteristics = clean(distinctiveCharacteristics);
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public void setTimeProvided(boolean timeProvided) { this.timeProvided = timeProvided; }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    @PrePersist
    void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public AppUser getReporter() { return reporter; }
    public Category getCategory() { return category; }
    public Location getLocation() { return location; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getIdentifyingDetails() { return identifyingDetails; }
    public String getColor() { return color; }
    public String getBrand() { return brand; }
    public String getLandmark() { return landmark; }
    public String getDistinctiveCharacteristics() { return distinctiveCharacteristics; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public boolean isTimeProvided() { return timeProvided; }
    public String getImageUrl() { return imageUrl; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getItemStatus() { return itemStatus; }
    public ReportStatus getStatus() { return status; }
    public void setStatus(ReportStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
