-- =============================================
-- HUES federation bootstrap schema + seed data
-- =============================================

CREATE TABLE IF NOT EXISTS hues_user (
    username VARCHAR(50) PRIMARY KEY,
    email VARCHAR(100) UNIQUE NOT NULL,
    email_verified BOOLEAN DEFAULT TRUE,
    name VARCHAR(100),
    birthdate DATE,
    gender INT CHECK (gender IN (1,2)),
    avatar_url TEXT,
    phone VARCHAR(20),
    phone_verified BOOLEAN DEFAULT FALSE,
    password VARCHAR(255) DEFAULT 'pbkdf2_sha256$120000$aHVlcy1kZW1vLXNhbHQtdjE=$btuOmvEnreh/OQGfQCaSEkWe6E3yyoL7m7HcRRT/5pw=',
    religion_id INT,
    citizen_id VARCHAR(20) UNIQUE,
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS custom_wide_user (
    id VARCHAR(255) PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(100),
    password VARCHAR(255),
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    department VARCHAR(100),
    enabled BOOLEAN DEFAULT TRUE,
    email_verified BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

ALTER TABLE hues_user
ADD COLUMN IF NOT EXISTS password VARCHAR(255)
DEFAULT 'pbkdf2_sha256$120000$aHVlcy1kZW1vLXNhbHQtdjE=$btuOmvEnreh/OQGfQCaSEkWe6E3yyoL7m7HcRRT/5pw=';

UPDATE hues_user
SET password = 'pbkdf2_sha256$120000$aHVlcy1kZW1vLXNhbHQtdjE=$btuOmvEnreh/OQGfQCaSEkWe6E3yyoL7m7HcRRT/5pw='
WHERE password IS NULL OR password = '';

CREATE TABLE IF NOT EXISTS hues_user_address (
    id SERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL REFERENCES hues_user(username) ON DELETE CASCADE,
    address_type INT NOT NULL CHECK (address_type IN (1,2,3)),
    province_id INT NOT NULL,
    ward_id INT NOT NULL,
    address_line TEXT
);

CREATE INDEX IF NOT EXISTS idx_hues_user_address_username ON hues_user_address(username);

CREATE OR REPLACE FUNCTION check_hues_user_address_max_3()
RETURNS trigger AS $$
BEGIN
    IF (
        SELECT COUNT(*)
        FROM hues_user_address
        WHERE username = NEW.username
          AND (TG_OP = 'INSERT' OR id <> NEW.id)
    ) >= 3 THEN
        RAISE EXCEPTION 'A user can have at most 3 addresses';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_hues_user_address_max_3 ON hues_user_address;
CREATE TRIGGER trg_hues_user_address_max_3
BEFORE INSERT OR UPDATE ON hues_user_address
FOR EACH ROW
EXECUTE FUNCTION check_hues_user_address_max_3();

-- =============================================
-- INSERT hues_user (30 users)
-- =============================================
INSERT INTO hues_user (username, email, email_verified, name, birthdate, gender, avatar_url, phone, phone_verified, religion_id, citizen_id, enabled, created_at, updated_at)
VALUES
('an_nguyen',      'an.nguyen@gmail.com',      true,  'Nguyễn Văn An',        '1990-03-15', 1, 'https://avatar.example.com/an_nguyen.jpg',      '0901111111', true,  1, '001090000001', true,  NOW(), NOW()),
('binh_tran',      'binh.tran@gmail.com',      true,  'Trần Thị Bình',        '1995-07-22', 2, 'https://avatar.example.com/binh_tran.jpg',      '0902222222', true,  2, '001095000002', true,  NOW(), NOW()),
('cuong_le',       'cuong.le@gmail.com',       true,  'Lê Văn Cường',         '1988-11-30', 1, 'https://avatar.example.com/cuong_le.jpg',       '0903333333', true,  1, '001088000003', true,  NOW(), NOW()),
('dung_pham',      'dung.pham@gmail.com',      true,  'Phạm Thị Dung',        '1998-05-10', 2, 'https://avatar.example.com/dung_pham.jpg',      '0904444444', false, 3, '001098000004', true,  NOW(), NOW()),
('em_hoang',       'em.hoang@gmail.com',       true,  'Hoàng Văn Em',         '1993-09-18', 1, 'https://avatar.example.com/em_hoang.jpg',       '0905555555', true,  2, '001093000005', true,  NOW(), NOW()),
('phuong_vo',      'phuong.vo@gmail.com',      true,  'Võ Thị Phương',        '1997-01-25', 2, 'https://avatar.example.com/phuong_vo.jpg',      '0906666666', true,  1, '001097000006', true,  NOW(), NOW()),
('giang_bui',      'giang.bui@gmail.com',      true,  'Bùi Văn Giang',        '1985-12-05', 1, 'https://avatar.example.com/giang_bui.jpg',      '0907777777', false, 4, '001085000007', true,  NOW(), NOW()),
('hoa_dang',       'hoa.dang@gmail.com',       true,  'Đặng Thị Hoa',         '2000-04-14', 2, 'https://avatar.example.com/hoa_dang.jpg',       '0908888888', true,  1, '001100000008', true,  NOW(), NOW()),
('hung_dinh',      'hung.dinh@gmail.com',      true,  'Đinh Văn Hùng',        '1992-08-20', 1, 'https://avatar.example.com/hung_dinh.jpg',      '0909999999', true,  2, '001092000009', true,  NOW(), NOW()),
('lan_do',         'lan.do@gmail.com',         true,  'Đỗ Thị Lan',           '1996-02-28', 2, 'https://avatar.example.com/lan_do.jpg',         '0910000000', true,  3, '001096000010', true,  NOW(), NOW()),
('minh_cao',       'minh.cao@gmail.com',       true,  'Cao Văn Minh',         '1991-06-17', 1, 'https://avatar.example.com/minh_cao.jpg',       '0911111111', true,  1, '001091000011', true,  NOW(), NOW()),
('nga_trinh',      'nga.trinh@gmail.com',      true,  'Trịnh Thị Nga',        '1999-10-03', 2, 'https://avatar.example.com/nga_trinh.jpg',      '0912222222', false, 2, '001099000012', true,  NOW(), NOW()),
('oanh_ly',        'oanh.ly@gmail.com',        true,  'Lý Thị Oanh',          '1987-03-22', 2, 'https://avatar.example.com/oanh_ly.jpg',        '0913333333', true,  5, '001087000013', true,  NOW(), NOW()),
('phuc_ngo',       'phuc.ngo@gmail.com',       true,  'Ngô Văn Phúc',         '1994-07-11', 1, 'https://avatar.example.com/phuc_ngo.jpg',       '0914444444', true,  1, '001094000014', true,  NOW(), NOW()),
('quynh_ha',       'quynh.ha@gmail.com',       true,  'Hà Thị Quỳnh',         '2001-11-29', 2, 'https://avatar.example.com/quynh_ha.jpg',       '0915555555', true,  2, '001101000015', true,  NOW(), NOW()),
('son_truong',     'son.truong@gmail.com',     true,  'Trương Văn Sơn',       '1989-05-07', 1, 'https://avatar.example.com/son_truong.jpg',     '0916666666', false, 3, '001089000016', true,  NOW(), NOW()),
('thuy_mai',       'thuy.mai@gmail.com',       true,  'Mai Thị Thúy',         '1996-09-15', 2, 'https://avatar.example.com/thuy_mai.jpg',       '0917777777', true,  1, '001096000017', true,  NOW(), NOW()),
('tuan_luong',     'tuan.luong@gmail.com',     true,  'Lương Anh Tuấn',       '1983-01-20', 1, 'https://avatar.example.com/tuan_luong.jpg',     '0918888888', true,  4, '001083000018', true,  NOW(), NOW()),
('uyen_phan',      'uyen.phan@gmail.com',      true,  'Phan Thị Uyên',        '1998-06-08', 2, 'https://avatar.example.com/uyen_phan.jpg',      '0919999999', true,  2, '001098000019', true,  NOW(), NOW()),
('viet_tang',      'viet.tang@gmail.com',      true,  'Tăng Văn Việt',        '1990-10-25', 1, 'https://avatar.example.com/viet_tang.jpg',      '0920000000', false, 1, '001090000020', true,  NOW(), NOW()),
('xuan_lam',       'xuan.lam@gmail.com',       true,  'Lâm Thị Xuân',         '1995-02-13', 2, 'https://avatar.example.com/xuan_lam.jpg',       '0921111111', true,  3, '001095000021', true,  NOW(), NOW()),
('yen_chu',        'yen.chu@gmail.com',        true,  'Chu Thị Yến',          '1993-07-30', 2, 'https://avatar.example.com/yen_chu.jpg',        '0922222222', true,  1, '001093000022', true,  NOW(), NOW()),
('bach_thai',      'bach.thai@gmail.com',      true,  'Thái Văn Bách',        '1986-12-18', 1, 'https://avatar.example.com/bach_thai.jpg',      '0923333333', true,  2, '001086000023', true,  NOW(), NOW()),
('cam_vuong',      'cam.vuong@gmail.com',      true,  'Vương Thị Cẩm',        '2002-04-05', 2, 'https://avatar.example.com/cam_vuong.jpg',      '0924444444', false, 1, '001102000024', true,  NOW(), NOW()),
('dat_trieu',      'dat.trieu@gmail.com',      true,  'Triệu Văn Đạt',        '1991-08-23', 1, 'https://avatar.example.com/dat_trieu.jpg',      '0925555555', true,  5, '001091000025', true,  NOW(), NOW()),
('hanh_duong',     'hanh.duong@gmail.com',     true,  'Dương Thị Hạnh',       '1997-03-10', 2, 'https://avatar.example.com/hanh_duong.jpg',     '0926666666', true,  2, '001097000026', true,  NOW(), NOW()),
('khanh_tong',     'khanh.tong@gmail.com',     true,  'Tống Văn Khánh',       '1984-07-28', 1, 'https://avatar.example.com/khanh_tong.jpg',     '0927777777', true,  1, '001084000027', true,  NOW(), NOW()),
('linh_than',      'linh.than@gmail.com',      true,  'Thân Thị Linh',        '1999-11-16', 2, 'https://avatar.example.com/linh_than.jpg',      '0928888888', false, 3, '001099000028', true,  NOW(), NOW()),
('nam_bao',        'nam.bao@gmail.com',        true,  'Bảo Văn Nam',          '1992-05-04', 1, 'https://avatar.example.com/nam_bao.jpg',        '0929999999', true,  1, '001092000029', true,  NOW(), NOW()),
('disabled_user',  'disabled@example.com',     false, 'Tài Khoản Bị Khóa',    '1990-01-01', 1, NULL,                                            '0900000000', false, 2, '001090000030', false, NOW(), NOW());

-- =============================================
-- INSERT hues_user_address
-- province_id: 79=HCM, 1=HN, 48=ĐN, 92=CT, 74=BD, 68=DL, 56=BD, 31=HP
-- address_type: 1=nhà riêng, 2=cơ quan, 3=khác
-- =============================================
INSERT INTO hues_user_address (username, address_type, province_id, ward_id, address_line)
VALUES
('an_nguyen',   1, 79, 26734, '123 Lê Lợi, P.Bến Nghé, Q.1'),
('an_nguyen',   2, 79, 26737, '45 Nguyễn Huệ, P.Bến Nghé, Q.1'),
('an_nguyen',   3, 79, 26740, '88 Điện Biên Phủ, P.Đakao, Q.1'),
('binh_tran',   1, 1,  1,     '12 Phố Huế, P.Phạm Đình Hổ, Q.Hai Bà Trưng'),
('binh_tran',   2, 1,  4,     '56 Hai Bà Trưng, P.Tràng Tiền, Q.Hoàn Kiếm'),
('cuong_le',    1, 48, 20194, '77 Trần Phú, P.Thạch Thang, Q.Hải Châu'),
('cuong_le',    2, 48, 20195, '33 Lý Tự Trọng, P.Thạch Thang, Q.Hải Châu'),
('dung_pham',   1, 92, 31149, '99 Nguyễn Trãi, P.An Hội, Q.Ninh Kiều'),
('em_hoang',    1, 79, 26743, '200 Võ Văn Tần, P.6, Q.3'),
('em_hoang',    2, 79, 26746, '15 Nam Kỳ Khởi Nghĩa, P.Nguyễn Thái Bình, Q.1'),
('phuong_vo',   1, 79, 26749, '50 Pasteur, P.Nguyễn Thái Bình, Q.1'),
('phuong_vo',   2, 79, 26752, '10 Lê Duẩn, P.Bến Nghé, Q.1'),
('phuong_vo',   3, 74, 25942, '22 Đại lộ Bình Dương, P.Phú Hòa, TP.TDM'),
('giang_bui',   1, 31, 10507, '66 Lạch Tray, P.Đằng Giang, Q.Ngô Quyền'),
('giang_bui',   2, 31, 10510, '18 Cầu Đất, P.Cầu Đất, Q.Ngô Quyền'),
('hoa_dang',    1, 1,  7,     '5 Hoàng Diệu, P.Điện Biên, Q.Ba Đình'),
('hoa_dang',    2, 1,  10,    '30 Phan Đình Phùng, P.Điện Biên, Q.Ba Đình'),
('hung_dinh',   1, 79, 26755, '111 Nguyễn Thị Minh Khai, P.6, Q.3'),
('hung_dinh',   2, 79, 26758, '77 Cách Mạng Tháng 8, P.6, Q.3'),
('lan_do',      1, 48, 20197, '44 Nguyễn Văn Linh, P.Nam Dương, Q.Hải Châu'),
('minh_cao',    1, 79, 26761, '8 Võ Thị Sáu, P.Đakao, Q.1'),
('minh_cao',    2, 79, 26764, '120 Hai Bà Trưng, P.Đakao, Q.1'),
('minh_cao',    3, 79, 26767, '35 Đinh Tiên Hoàng, P.Đakao, Q.1'),
('nga_trinh',   1, 74, 25945, '60 Thích Quảng Đức, P.Phú Cường, TP.TDM'),
('oanh_ly',     1, 79, 26770, '25 Trương Định, P.Võ Thị Sáu, Q.3'),
('oanh_ly',     2, 79, 26773, '88 Lê Quý Đôn, P.Võ Thị Sáu, Q.3'),
('phuc_ngo',    1, 92, 31152, '14 Mậu Thân, P.Xuân Khánh, Q.Ninh Kiều'),
('phuc_ngo',    2, 92, 31155, '55 30 Tháng 4, P.Hưng Lợi, Q.Ninh Kiều'),
('quynh_ha',    1, 1,  13,    '3 Lý Thường Kiệt, P.Hàng Bài, Q.Hoàn Kiếm'),
('quynh_ha',    2, 1,  16,    '90 Trần Hưng Đạo, P.Cửa Nam, Q.Hoàn Kiếm'),
('quynh_ha',    3, 1,  19,    '17 Bà Triệu, P.Hàng Bài, Q.Hoàn Kiếm'),
('son_truong',  1, 68, 24846, '10 Hùng Vương, P.Tân Lợi, TP.Buôn Ma Thuột'),
('thuy_mai',    1, 79, 26776, '42 Nguyễn Đình Chiểu, P.Võ Thị Sáu, Q.3'),
('thuy_mai',    2, 79, 26779, '16 Bùi Thị Xuân, P.Phạm Ngũ Lão, Q.1'),
('tuan_luong',  1, 79, 26782, '99 Nguyễn Trãi, P.Nguyễn Cư Trinh, Q.1'),
('tuan_luong',  2, 79, 26785, '55 Trần Bình Trọng, P.5, Q.5'),
('tuan_luong',  3, 74, 25948, '33 Nguyễn Văn Tiết, P.Lái Thiêu, TX.Thuận An'),
('uyen_phan',   1, 1,  22,    '7 Ngô Quyền, P.Lý Thái Tổ, Q.Hoàn Kiếm'),
('uyen_phan',   2, 1,  25,    '21 Tràng Thi, P.Hàng Bông, Q.Hoàn Kiếm'),
('viet_tang',   1, 48, 20200, '88 Điện Biên Phủ, P.Chính Gián, Q.Thanh Khê'),
('xuan_lam',    1, 79, 26788, '5 Huỳnh Tịnh Của, P.8, Q.3'),
('xuan_lam',    2, 79, 26791, '30 Võ Văn Tần, P.5, Q.3'),
('yen_chu',     1, 1,  28,    '44 Đội Cấn, P.Đội Cấn, Q.Ba Đình'),
('bach_thai',   1, 79, 26794, '18 Lê Thánh Tôn, P.Bến Nghé, Q.1'),
('bach_thai',   2, 79, 26797, '62 Mạc Thị Bưởi, P.Bến Nghé, Q.1'),
('cam_vuong',   1, 92, 31158, '77 Ngô Gia Tự, P.An Nghiệp, Q.Ninh Kiều'),
('dat_trieu',   1, 79, 26800, '11 Nguyễn Bỉnh Khiêm, P.Đakao, Q.1'),
('dat_trieu',   2, 79, 26803, '90 Đinh Tiên Hoàng, P.Đakao, Q.1'),
('hanh_duong',  1, 74, 25951, '25 Yersin, P.Phú Cường, TP.TDM'),
('hanh_duong',  2, 74, 25954, '8 Hoàng Hoa Thám, P.Hiệp Thành, TP.TDM'),
('khanh_tong',  1, 48, 20203, '33 Lê Lợi, P.Thạch Thang, Q.Hải Châu'),
('khanh_tong',  2, 48, 20206, '15 Trần Phú, P.Hải Châu 1, Q.Hải Châu'),
('linh_than',   1, 79, 26806, '66 Trương Định, P.6, Q.3'),
('nam_bao',     1, 1,  31,    '19 Lò Đúc, P.Phạm Đình Hổ, Q.Hai Bà Trưng'),
('nam_bao',     2, 1,  34,    '77 Nguyễn Du, P.Nguyễn Du, Q.Hai Bà Trưng');
