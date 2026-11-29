CREATE TABLE contact_states (
                                id          VARCHAR(64)  PRIMARY KEY,
                                name        VARCHAR(120) NOT NULL,
                                sort_order  INTEGER      NOT NULL
);

CREATE TABLE contact_offices (
                                 id          VARCHAR(64)  PRIMARY KEY,
                                 state_id    VARCHAR(64)  NOT NULL REFERENCES contact_states (id),
                                 name        VARCHAR(120) NOT NULL,
                                 address     VARCHAR(500) NOT NULL,
                                 sort_order  INTEGER      NOT NULL
);

CREATE INDEX idx_contact_offices_state ON contact_offices (state_id, sort_order);

INSERT INTO contact_states (id, name, sort_order) VALUES
    ('andhra-pradesh', 'Andhra Pradesh', 1),
    ('karnataka',      'Karnataka',      2),
    ('tamilnadu',      'Tamilnadu',      3),
    ('telangana',      'Telangana',      4);

INSERT INTO contact_offices (id, state_id, name, address, sort_order) VALUES
    ('ap-location-1', 'andhra-pradesh', 'Tenali',       'Tenali: door no., street, town, district, PIN code',       1),
    ('ap-location-2', 'andhra-pradesh', 'Amartaluru',   'Amartaluru: door no., street, town, district, PIN code',   2),
    ('ap-location-3', 'andhra-pradesh', 'Palakollu',    'Palakollu: door no., street, town, district, PIN code',    3),
    ('ap-location-4', 'andhra-pradesh', 'Cheybrolu',    'Cheybrolu: door no., street, town, district, PIN code',    4),
    ('ka-location-1', 'karnataka',      'Bangalore',     'Bangalore: door no., street, town, district, PIN code',    1),
    ('tn-location-1', 'tamilnadu',      'Chennai',       'Chennai: door no., street, town, district, PIN code',      1),
    ('tg-location-1', 'telangana',      'Hyderabad',     'Hyderabad: door no., street, town, district, PIN code',    1);
