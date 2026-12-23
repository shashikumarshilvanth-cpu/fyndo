package in.fyndo.report;

import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class ReportQuery {
    private String kind = "all";
    private String q;
    private String category;
    private String city;
    private String location;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate from;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate to;
    private ReportStatus status;
    private boolean includeRecovered;
    private boolean includeHidden;
    private int page;
    private int size = 20;
    private String sort = "occurredAt";
    private Sort.Direction direction = Sort.Direction.DESC;

    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getQ() { return q; }
    public void setQ(String q) { this.q = q; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public LocalDate getFrom() { return from; }
    public void setFrom(LocalDate from) { this.from = from; }
    public LocalDate getTo() { return to; }
    public void setTo(LocalDate to) { this.to = to; }
    public ReportStatus getStatus() { return status; }
    public void setStatus(ReportStatus status) { this.status = status; }
    public boolean isIncludeRecovered() { return includeRecovered; }
    public void setIncludeRecovered(boolean includeRecovered) { this.includeRecovered = includeRecovered; }
    public boolean isIncludeHidden() { return includeHidden; }
    public void setIncludeHidden(boolean includeHidden) { this.includeHidden = includeHidden; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }
    public String getSort() { return sort; }
    public void setSort(String sort) { this.sort = sort; }
    public Sort.Direction getDirection() { return direction; }
    public void setDirection(Sort.Direction direction) { this.direction = direction; }
}
