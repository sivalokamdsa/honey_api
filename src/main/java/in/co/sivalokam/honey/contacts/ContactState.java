package in.co.sivalokam.honey.contacts;

import jakarta.persistence.*;

import java.util.List;

@Entity
@Table(name = "contact_states")
public class ContactState {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @OneToMany(mappedBy = "state")
    @OrderBy("sortOrder ASC")
    private List<ContactOffice> offices;

    protected ContactState() {
        // required by JPA
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getSortOrder() { return sortOrder; }
    public List<ContactOffice> getOffices() { return offices; }
}
