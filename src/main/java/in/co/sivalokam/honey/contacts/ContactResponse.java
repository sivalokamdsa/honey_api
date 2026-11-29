package in.co.sivalokam.honey.contacts;

import java.util.List;

public record ContactResponse(String name, List<OfficeResponse> offices) {

    public record OfficeResponse(String id, String name, String address) {

        static OfficeResponse from(ContactOffice o) {
            return new OfficeResponse(o.getId(), o.getName(), o.getAddress());
        }
    }

    static ContactResponse from(ContactState s) {
        return new ContactResponse(s.getName(),
                s.getOffices().stream().map(OfficeResponse::from).toList());
    }
}
