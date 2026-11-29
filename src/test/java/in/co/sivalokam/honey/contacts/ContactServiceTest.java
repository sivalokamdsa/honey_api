package in.co.sivalokam.honey.contacts;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ContactServiceTest {

    @Test
    void groupsOfficesUnderEachStateInOrder() {
        ContactStateRepository states = mock(ContactStateRepository.class);
        ContactState karnataka = mock(ContactState.class);
        ContactOffice bangalore = mock(ContactOffice.class);

        when(karnataka.getName()).thenReturn("Karnataka");
        when(karnataka.getOffices()).thenReturn(List.of(bangalore));
        when(bangalore.getId()).thenReturn("ka-location-1");
        when(bangalore.getName()).thenReturn("Bangalore");
        when(bangalore.getAddress()).thenReturn("Bangalore: door no., street, town, district, PIN code");
        when(states.findAllByOrderBySortOrderAsc()).thenReturn(List.of(karnataka));

        List<ContactResponse> result = new ContactService(states).listContacts();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Karnataka");
        assertThat(result.get(0).offices()).containsExactly(new ContactResponse.OfficeResponse(
                "ka-location-1", "Bangalore", "Bangalore: door no., street, town, district, PIN code"));
    }

    @Test
    void returnsEmptyListWhenNoStates() {
        ContactStateRepository states = mock(ContactStateRepository.class);
        when(states.findAllByOrderBySortOrderAsc()).thenReturn(List.of());

        assertThat(new ContactService(states).listContacts()).isEmpty();
    }
}
