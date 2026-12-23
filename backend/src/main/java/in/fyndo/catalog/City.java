package in.fyndo.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cities")
public class City {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(nullable = false, length = 100)
    private String state;
    @Column(nullable = false, length = 100)
    private String country = "India";
    @Column(nullable = false, unique = true, length = 120)
    private String slug;
    @Column(nullable = false)
    private boolean active = true;

    protected City() { }
    public City(String name, String state, String country, String slug) {
        this.name = name; this.state = state; this.country = country; this.slug = slug; this.active = true;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getState() { return state; }
    public String getCountry() { return country; }
    public String getSlug() { return slug; }
    public boolean isActive() { return active; }
}
