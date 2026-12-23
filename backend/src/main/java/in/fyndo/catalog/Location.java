package in.fyndo.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "locations", uniqueConstraints = @UniqueConstraint(name = "uq_locations_city_normalized", columnNames = {"city_id", "normalized_name"}))
public class Location {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "city_id", nullable = false)
    private City city;
    @Column(nullable = false, length = 140)
    private String name;
    @Column(name = "normalized_name", nullable = false, length = 140)
    private String normalizedName;
    @Column(nullable = false)
    private boolean active = true;

    protected Location() { }
    public Location(City city, String name, String normalizedName) {
        this.city = city;
        this.name = name;
        this.normalizedName = normalizedName;
    }
    public Long getId() { return id; }
    public City getCity() { return city; }
    public String getName() { return name; }
    public String getNormalizedName() { return normalizedName; }
    public boolean isActive() { return active; }
}
