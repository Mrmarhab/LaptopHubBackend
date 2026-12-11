-- ==========================================
-- INSERT 9 PROVINCES
-- ==========================================

INSERT INTO laptophub.provinces (
    id,
    code,
    name
)
VALUES
    (1, 'WP',  'Western'),
    (2, 'CP',  'Central'),
    (3, 'SP',  'Southern'),
    (4, 'NP',  'Northern'),
    (5, 'EP',  'Eastern'),
    (6, 'NWP', 'North Western'),
    (7, 'NCP', 'North Central'),
    (8, 'UP',  'Uva'),
    (9, 'SG',  'Sabaragamuwa');


-- ==========================================
-- INSERT 25 DISTRICTS
-- ==========================================

INSERT INTO laptophub.districts (
    id,
    province_id,
    code,
    name
)
VALUES

    -- Western Province

    (1, 1, 'D01', 'Colombo'),
    (2, 1, 'D02', 'Gampaha'),
    (3, 1, 'D03', 'Kalutara'),

    -- Central Province

    (4, 2, 'D04', 'Kandy'),
    (5, 2, 'D05', 'Matale'),
    (6, 2, 'D06', 'Nuwara Eliya'),

    -- Southern Province

    (7, 3, 'D07', 'Galle'),
    (8, 3, 'D08', 'Matara'),
    (9, 3, 'D09', 'Hambantota'),

    -- Northern Province

    (10, 4, 'D10', 'Jaffna'),
    (11, 4, 'D11', 'Kilinochchi'),
    (12, 4, 'D12', 'Mannar'),
    (13, 4, 'D13', 'Mullaitivu'),
    (14, 4, 'D14', 'Vavuniya'),

    -- Eastern Province

    (15, 5, 'D15', 'Trincomalee'),
    (16, 5, 'D16', 'Batticaloa'),
    (17, 5, 'D17', 'Ampara'),

    -- North Western Province

    (18, 6, 'D18', 'Kurunegala'),
    (19, 6, 'D19', 'Puttalam'),

    -- North Central Province

    (20, 7, 'D20', 'Anuradhapura'),
    (21, 7, 'D21', 'Polonnaruwa'),

    -- Uva Province

    (22, 8, 'D22', 'Badulla'),
    (23, 8, 'D23', 'Monaragala'),

    -- Sabaragamuwa Province

    (24, 9, 'D24', 'Ratnapura'),
    (25, 9, 'D25', 'Kegalle');