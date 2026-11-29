package in.co.sivalokam.honey.contacts;

import jakarta.persistence.*;

@Entity
@Table(name = "contact_offices")
public class ContactOffice {

    @Id
    @Column(length = 64)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "state_id", nullable = false)
    private ContactState state;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 500)
    private String address;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected ContactOffice() {
        // required by JPA
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public int getSortOrder() { return sortOrder; }
}
