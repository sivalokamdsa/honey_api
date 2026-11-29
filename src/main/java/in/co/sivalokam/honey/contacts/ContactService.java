package in.co.sivalokam.honey.contacts;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ContactService {

    private final ContactStateRepository states;

    public ContactService(ContactStateRepository states) {
        this.states = states;
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> listContacts() {
        return states.findAllByOrderBySortOrderAsc().stream()
                .map(ContactResponse::from)
                .toList();
    }
}
