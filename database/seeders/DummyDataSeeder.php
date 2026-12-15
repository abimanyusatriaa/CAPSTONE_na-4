<?php

namespace Database\Seeders;

use App\Models\Anak;
use App\Models\Diagnosis;
use App\Models\Dusun;
use App\Models\HasilChecklist;
use App\Models\Imunisasi;
use App\Models\Kalurahan;
use App\Models\Kunjungan;
use App\Models\Pemeriksaan;
use App\Models\Posyandu;
use App\Models\TindakLanjut;
use App\Models\User;
use App\Models\Vaksin;
use App\Models\Validasi;
use Carbon\Carbon;
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\Hash;
use Faker\Factory as Faker;

class DummyDataSeeder extends Seeder
{
    private $faker;
    private $now;
    private $passwordHash;

    // 10 posyandu aktif dari data master asli Puskesmas Gamping 1 (5 per kalurahan).
    // Mengaktifkan Melati dan Mawar di kedua kalurahan agar label ganda ikut teruji.
    // Koordinat sementara (DUMMY) khusus untuk pengujian tampilan peta dashboard.
    // 39 posyandu lain tetap ada di tabel posyandus tanpa data kader/anak/kunjungan/pemeriksaan.
    private array $posyanduDefs = [
        // Ambarketawang (mode: bebas)
        ['nama' => 'Melati',      'kelurahan' => 'Ambarketawang', 'alamat' => 'Depok, Ambarketawang, Gamping, Sleman',       'no_telepon' => '0274-798001', 'nama_pic' => 'Sri Wahyuni',         'latitude' => -7.7941200, 'longitude' => 110.3225400],
        ['nama' => 'Mawar',       'kelurahan' => 'Ambarketawang', 'alamat' => 'Kalimanjung, Ambarketawang, Gamping, Sleman', 'no_telepon' => '0274-798002', 'nama_pic' => 'Endang Sulistyowati', 'latitude' => -7.7905300, 'longitude' => 110.3267100],
        ['nama' => 'Ambarsari',   'kelurahan' => 'Ambarketawang', 'alamat' => 'Gamping Lor, Ambarketawang, Gamping, Sleman', 'no_telepon' => '0274-798003', 'nama_pic' => 'Tutik Rahayu',        'latitude' => -7.7928500, 'longitude' => 110.3291000],
        ['nama' => 'Balita Ria',  'kelurahan' => 'Ambarketawang', 'alamat' => 'Mejing Kidul, Ambarketawang, Gamping, Sleman','no_telepon' => '0274-798004', 'nama_pic' => 'Siti Aminah',         'latitude' => -7.7962000, 'longitude' => 110.3248000],
        ['nama' => 'Matahari 1',  'kelurahan' => 'Ambarketawang', 'alamat' => 'RW 01, Ambarketawang, Gamping, Sleman',       'no_telepon' => '0274-798005', 'nama_pic' => 'Suparmi',             'latitude' => -7.7889000, 'longitude' => 110.3219000],
        // Balecatur (mode: terikat_dusun)
        ['nama' => 'Melati',      'kelurahan' => 'Balecatur',     'alamat' => 'Ngaran, Balecatur, Gamping, Sleman',          'no_telepon' => '0274-798006', 'nama_pic' => 'Warsini',             'latitude' => -7.8012400, 'longitude' => 110.3086200],
        ['nama' => 'Mawar',       'kelurahan' => 'Balecatur',     'alamat' => 'Jatisawit & Temuwuh Kidul, Balecatur, Gamping, Sleman', 'no_telepon' => '0274-798007', 'nama_pic' => 'Hartini', 'latitude' => -7.8044500, 'longitude' => 110.3029000],
        ['nama' => 'Mekarsari',   'kelurahan' => 'Balecatur',     'alamat' => 'Pasekan Kidul, Balecatur, Gamping, Sleman',   'no_telepon' => '0274-798008', 'nama_pic' => 'Yulianti',            'latitude' => -7.7998000, 'longitude' => 110.3051000],
        ['nama' => 'Arum Melati', 'kelurahan' => 'Balecatur',     'alamat' => 'Pasekan Lor, Balecatur, Gamping, Sleman',     'no_telepon' => '0274-798009', 'nama_pic' => 'Suharni',             'latitude' => -7.8065000, 'longitude' => 110.3102000],
        ['nama' => 'Bakti Siwi',  'kelurahan' => 'Balecatur',     'alamat' => 'Jitengan, Balecatur, Gamping, Sleman',        'no_telepon' => '0274-798010', 'nama_pic' => 'Ngatini',             'latitude' => -7.8029000, 'longitude' => 110.2995000],
    ];

    // Realistic female Indonesian names for bidan/kader
    private array $namaPerempuan = [
        'Siti Nurhaliza', 'Dewi Kusumawati', 'Ratna Puspitasari', 'Wulandari Setyowati',
        'Indah Permatasari', 'Yuni Astuti', 'Rina Suryani', 'Lestari Handayani',
        'Mulyani Widiastuti', 'Suci Rahmawati', 'Fitri Anggraeni', 'Dian Maharani',
        'Kartika Sari', 'Wahyu Lestari', 'Tri Wahyuningsih', 'Puji Rahayu',
        'Nurul Hidayati', 'Eka Wulandari', 'Dwi Setyaningsih', 'Retno Wulanningrum',
        'Titik Sumarsih', 'Lasinem Wigati', 'Sumarni', 'Darmi Lestari',
    ];

    // Realistic child names
    private array $namaAnak = [
        'Ahmad Fauzan', 'Aisyah Putri', 'Bintang Pratama', 'Cantika Dewi',
        'Dafa Ardiansyah', 'Elina Maharani', 'Farhan Maulana', 'Gita Puspita',
        'Hafiz Ramadhan', 'Intan Nuraini', 'Joko Purnomo', 'Keyla Azzahra',
        'Lutfi Hakim', 'Maulida Sari', 'Naufal Akhdan', 'Olivia Ramadhani',
        'Prasetyo Aji', 'Qonita Zahra', 'Rizki Aditya', 'Salma Khairunnisa',
        'Tegar Firmansyah', 'Umi Habibah', 'Vanessa Aurelia', 'Wahyu Saputra',
        'Yusuf Abdillah', 'Zahra Amelia', 'Arya Wicaksana', 'Bunga Citra',
        'Candra Wijaya', 'Diana Kusuma', 'Erlangga Putra', 'Fatimah Azzahra',
        'Galih Pramudya', 'Hanifa Salwa', 'Ilham Maulidi', 'Jasmine Putri',
        'Kayla Rahmadani', 'Luthfi Saputra', 'Melati Indah', 'Nadia Safitri',
        'Omar Firdaus', 'Putri Ayu', 'Rafa Dzaki', 'Syifa Amira',
        'Taufiq Hidayat', 'Ulfah Mariyam', 'Vino Prayoga', 'Wening Galih',
        'Yudha Pratama', 'Zidan Arfan', 'Alifah Nabilah', 'Bagas Saputro',
        'Chelsea Amanda', 'Desta Wahyudi', 'Estu Dwi', 'Fadhil Akbar',
        'Ghani Mahesa', 'Hanum Salsabila', 'Iqbal Ramadhani', 'Jelita Maharani',
        'Kenzo Aditama', 'Laras Sekar', 'Mahardika Putra', 'Nabila Syafira',
        'Okta Nugraha', 'Pandu Wibowo', 'Queena Artanti', 'Rayhan Maulana',
        'Salsabila Fitri', 'Teguh Prabowo', 'Umi Kalsum', 'Vira Anindya',
        'Wisnu Aji', 'Xavier Putra', 'Yolanda Safira', 'Zaki Firmansyah',
        'Alvaro Rehan', 'Bima Sakti', 'Cinta Aulia', 'Dhea Ananda',
        'Evan Maulana', 'Fira Oktaviani', 'Galuh Candra', 'Helmi Saputra',
        'Isyana Putri', 'Jihan Fathiya', 'Kevin Aditya', 'Listya Maharani',
        'Miftahul Jannah', 'Nando Prasetya', 'Ocha Dwi', 'Prita Maharani',
        'Raffa Athallah', 'Septi Wulandari', 'Tiara Amelia', 'Umar Faruq',
        'Viona Maharani', 'Wildan Fathurrahman', 'Xena Almira', 'Yoga Aditama',
        'Zulfan Hakim', 'Adelia Rahmah', 'Bagus Nugroho', 'Citra Kirana',
        'Dimas Anggara', 'Ema Sari', 'Farida Nur', 'Guntur Prabowo',
        'Hesti Purwanti', 'Irfan Habibi', 'Juwita Sari', 'Kurnia Aji',
        'Laila Majnun', 'Mutiara Kasih', 'Nanda Pratiwi', 'Oki Setiana',
        'Paramitha Dewi', 'Rangga Aditya', 'Shinta Dewi', 'Tomi Adriansyah',
    ];

    // Explicit mapping of child name to gender to ensure 100% realistic consistency
    private array $namaGenderMap = [
        // Laki-laki (56 nama)
        'Ahmad Fauzan' => 'Laki-laki',
        'Bintang Pratama' => 'Laki-laki',
        'Dafa Ardiansyah' => 'Laki-laki',
        'Farhan Maulana' => 'Laki-laki',
        'Hafiz Ramadhan' => 'Laki-laki',
        'Joko Purnomo' => 'Laki-laki',
        'Lutfi Hakim' => 'Laki-laki',
        'Naufal Akhdan' => 'Laki-laki',
        'Prasetyo Aji' => 'Laki-laki',
        'Rizki Aditya' => 'Laki-laki',
        'Tegar Firmansyah' => 'Laki-laki',
        'Wahyu Saputra' => 'Laki-laki',
        'Yusuf Abdillah' => 'Laki-laki',
        'Arya Wicaksana' => 'Laki-laki',
        'Candra Wijaya' => 'Laki-laki',
        'Erlangga Putra' => 'Laki-laki',
        'Galih Pramudya' => 'Laki-laki',
        'Ilham Maulidi' => 'Laki-laki',
        'Luthfi Saputra' => 'Laki-laki',
        'Omar Firdaus' => 'Laki-laki',
        'Rafa Dzaki' => 'Laki-laki',
        'Taufiq Hidayat' => 'Laki-laki',
        'Vino Prayoga' => 'Laki-laki',
        'Yudha Pratama' => 'Laki-laki',
        'Zidan Arfan' => 'Laki-laki',
        'Bagas Saputro' => 'Laki-laki',
        'Desta Wahyudi' => 'Laki-laki',
        'Fadhil Akbar' => 'Laki-laki',
        'Ghani Mahesa' => 'Laki-laki',
        'Iqbal Ramadhani' => 'Laki-laki',
        'Kenzo Aditama' => 'Laki-laki',
        'Mahardika Putra' => 'Laki-laki',
        'Okta Nugraha' => 'Laki-laki',
        'Pandu Wibowo' => 'Laki-laki',
        'Rayhan Maulana' => 'Laki-laki',
        'Teguh Prabowo' => 'Laki-laki',
        'Wisnu Aji' => 'Laki-laki',
        'Xavier Putra' => 'Laki-laki',
        'Zaki Firmansyah' => 'Laki-laki',
        'Alvaro Rehan' => 'Laki-laki',
        'Bima Sakti' => 'Laki-laki',
        'Evan Maulana' => 'Laki-laki',
        'Helmi Saputra' => 'Laki-laki',
        'Kevin Aditya' => 'Laki-laki',
        'Nando Prasetya' => 'Laki-laki',
        'Raffa Athallah' => 'Laki-laki',
        'Umar Faruq' => 'Laki-laki',
        'Wildan Fathurrahman' => 'Laki-laki',
        'Yoga Aditama' => 'Laki-laki',
        'Zulfan Hakim' => 'Laki-laki',
        'Bagus Nugroho' => 'Laki-laki',
        'Dimas Anggara' => 'Laki-laki',
        'Guntur Prabowo' => 'Laki-laki',
        'Irfan Habibi' => 'Laki-laki',
        'Kurnia Aji' => 'Laki-laki',
        'Rangga Aditya' => 'Laki-laki',
        'Tomi Adriansyah' => 'Laki-laki',

        // Perempuan (56 nama)
        'Aisyah Putri' => 'Perempuan',
        'Cantika Dewi' => 'Perempuan',
        'Elina Maharani' => 'Perempuan',
        'Gita Puspita' => 'Perempuan',
        'Intan Nuraini' => 'Perempuan',
        'Keyla Azzahra' => 'Perempuan',
        'Maulida Sari' => 'Perempuan',
        'Olivia Ramadhani' => 'Perempuan',
        'Qonita Zahra' => 'Perempuan',
        'Salma Khairunnisa' => 'Perempuan',
        'Umi Habibah' => 'Perempuan',
        'Vanessa Aurelia' => 'Perempuan',
        'Zahra Amelia' => 'Perempuan',
        'Bunga Citra' => 'Perempuan',
        'Diana Kusuma' => 'Perempuan',
        'Fatimah Azzahra' => 'Perempuan',
        'Hanifa Salwa' => 'Perempuan',
        'Jasmine Putri' => 'Perempuan',
        'Kayla Rahmadani' => 'Perempuan',
        'Melati Indah' => 'Perempuan',
        'Nadia Safitri' => 'Perempuan',
        'Putri Ayu' => 'Perempuan',
        'Syifa Amira' => 'Perempuan',
        'Ulfah Mariyam' => 'Perempuan',
        'Wening Galih' => 'Perempuan',
        'Alifah Nabilah' => 'Perempuan',
        'Chelsea Amanda' => 'Perempuan',
        'Estu Dwi' => 'Perempuan',
        'Hanum Salsabila' => 'Perempuan',
        'Jelita Maharani' => 'Perempuan',
        'Laras Sekar' => 'Perempuan',
        'Nabila Syafira' => 'Perempuan',
        'Queena Artanti' => 'Perempuan',
        'Salsabila Fitri' => 'Perempuan',
        'Umi Kalsum' => 'Perempuan',
        'Vira Anindya' => 'Perempuan',
        'Yolanda Safira' => 'Perempuan',
        'Cinta Aulia' => 'Perempuan',
        'Dhea Ananda' => 'Perempuan',
        'Fira Oktaviani' => 'Perempuan',
        'Galuh Candra' => 'Perempuan',
        'Isyana Putri' => 'Perempuan',
        'Jihan Fathiya' => 'Perempuan',
        'Listya Maharani' => 'Perempuan',
        'Miftahul Jannah' => 'Perempuan',
        'Ocha Dwi' => 'Perempuan',
        'Prita Maharani' => 'Perempuan',
        'Septi Wulandari' => 'Perempuan',
        'Tiara Amelia' => 'Perempuan',
        'Viona Maharani' => 'Perempuan',
        'Xena Almira' => 'Perempuan',
        'Adelia Rahmah' => 'Perempuan',
        'Citra Kirana' => 'Perempuan',
        'Ema Sari' => 'Perempuan',
        'Farida Nur' => 'Perempuan',
        'Hesti Purwanti' => 'Perempuan',
        'Juwita Sari' => 'Perempuan',
        'Laila Majnun' => 'Perempuan',
        'Mutiara Kasih' => 'Perempuan',
        'Nanda Pratiwi' => 'Perempuan',
        'Oki Setiana' => 'Perempuan',
        'Paramitha Dewi' => 'Perempuan',
        'Shinta Dewi' => 'Perempuan',
    ];

    private array $namaOrangTua = [
        'Budi Santoso', 'Agus Widodo', 'Haryanto Saputra', 'Slamet Riyadi',
        'Bambang Supriadi', 'Joko Susilo', 'Andi Prasetyo', 'Teguh Wibowo',
        'Darmawan Putra', 'Surya Adi', 'Wawan Setiawan', 'Hendra Gunawan',
        'Rudi Hartono', 'Yanto Suryono', 'Sigit Pramono', 'Eko Nugroho',
        'Fajar Budiman', 'Arif Hidayat', 'Maman Suryaman', 'Parno Widodo',
        'Sugeng Raharjo', 'Tulus Purnomo', 'Wahyudi Santosa', 'Mulyono Hadi',
        'Sutarno Wibisono', 'Poniman Darmo', 'Karno Suparman', 'Sugianto',
        'Harjono Wicaksono', 'Sutrisno Aji', 'Purwanto', 'Margono Saputra',
        'Suyanto Prabowo', 'Waluyo Hadi', 'Basuki Rahmat', 'Jumadi',
        'Sumanto Widodo', 'Tarno Subekti', 'Purnomo Aji', 'Sarjono Wibowo',
    ];

    // Vaccine master data (IDI schedule)
    private array $vaksinMaster = [
        ['nama' => 'Hepatitis B (HB-0)',        'jenis' => 'wajib',   'usia_ideal_bulan' => 0,  'usia_maks_bulan' => 1,   'keterangan' => 'Diberikan dalam 24 jam pertama setelah lahir'],
        ['nama' => 'BCG',                        'jenis' => 'wajib',   'usia_ideal_bulan' => 1,  'usia_maks_bulan' => 3,   'keterangan' => 'Mencegah tuberkulosis, diberikan pada lengan kanan atas'],
        ['nama' => 'Polio Tetes (OPV) 1',        'jenis' => 'wajib',   'usia_ideal_bulan' => 1,  'usia_maks_bulan' => 2,   'keterangan' => 'Polio oral dosis pertama'],
        ['nama' => 'DPT-HB-Hib 1',              'jenis' => 'wajib',   'usia_ideal_bulan' => 2,  'usia_maks_bulan' => 4,   'keterangan' => 'Dosis pertama vaksin kombinasi difteri, pertusis, tetanus, hepatitis B, dan Hib'],
        ['nama' => 'Polio Tetes (OPV) 2',        'jenis' => 'wajib',   'usia_ideal_bulan' => 2,  'usia_maks_bulan' => 4,   'keterangan' => 'Polio oral dosis kedua'],
        ['nama' => 'DPT-HB-Hib 2',              'jenis' => 'wajib',   'usia_ideal_bulan' => 3,  'usia_maks_bulan' => 5,   'keterangan' => 'Dosis kedua vaksin kombinasi'],
        ['nama' => 'Polio Tetes (OPV) 3',        'jenis' => 'wajib',   'usia_ideal_bulan' => 3,  'usia_maks_bulan' => 5,   'keterangan' => 'Polio oral dosis ketiga'],
        ['nama' => 'DPT-HB-Hib 3',              'jenis' => 'wajib',   'usia_ideal_bulan' => 4,  'usia_maks_bulan' => 6,   'keterangan' => 'Dosis ketiga vaksin kombinasi'],
        ['nama' => 'Polio Tetes (OPV) 4',        'jenis' => 'wajib',   'usia_ideal_bulan' => 4,  'usia_maks_bulan' => 6,   'keterangan' => 'Polio oral dosis keempat'],
        ['nama' => 'IPV (Polio Suntik)',          'jenis' => 'wajib',   'usia_ideal_bulan' => 4,  'usia_maks_bulan' => 12,  'keterangan' => 'Polio inactivated satu dosis, diberikan bersamaan dengan OPV 4'],
        ['nama' => 'Campak-Rubella (MR) 1',      'jenis' => 'wajib',   'usia_ideal_bulan' => 9,  'usia_maks_bulan' => 12,  'keterangan' => 'Mencegah campak dan rubella, dosis pertama'],
        ['nama' => 'DPT-HB-Hib Lanjutan',        'jenis' => 'wajib',   'usia_ideal_bulan' => 18, 'usia_maks_bulan' => 24,  'keterangan' => 'Booster vaksin kombinasi untuk memperkuat kekebalan'],
        ['nama' => 'Campak-Rubella (MR) Lanjutan','jenis' => 'wajib',   'usia_ideal_bulan' => 18, 'usia_maks_bulan' => 24,  'keterangan' => 'Booster campak-rubella'],
        ['nama' => 'Influenza',                   'jenis' => 'anjuran', 'usia_ideal_bulan' => 6,  'usia_maks_bulan' => null, 'keterangan' => 'Diulang setiap tahun, terutama untuk anak berisiko tinggi'],
        ['nama' => 'Tifoid',                      'jenis' => 'anjuran', 'usia_ideal_bulan' => 24, 'usia_maks_bulan' => null, 'keterangan' => 'Mencegah demam tifoid, diulang setiap 3 tahun'],
        ['nama' => 'Hepatitis A',                 'jenis' => 'anjuran', 'usia_ideal_bulan' => 12, 'usia_maks_bulan' => null, 'keterangan' => 'Diberikan 2 dosis dengan interval 6-12 bulan'],
        ['nama' => 'Varisela (Cacar Air)',         'jenis' => 'anjuran', 'usia_ideal_bulan' => 12, 'usia_maks_bulan' => null, 'keterangan' => 'Mencegah cacar air, diberikan mulai usia 12 bulan'],
    ];

    // Checklist questions by age group
    private array $checklistByAge = [
        'bayi' => [
            'Antropometri' => [
                'Berat badan sesuai usia berdasarkan KMS',
                'Tinggi badan sesuai standar WHO',
                'Lingkar kepala dalam rentang normal',
            ],
            'Motorik' => [
                'Dapat mengangkat kepala saat tengkurap',
                'Dapat menggenggam benda',
                'Dapat duduk dengan bantuan',
            ],
            'Bicara' => [
                'Dapat bersuara/mengoceh',
                'Merespons suara dengan menoleh',
            ],
        ],
        'balita' => [
            'Antropometri' => [
                'Berat badan sesuai usia berdasarkan KMS',
                'Tinggi badan sesuai standar WHO',
                'Lingkar kepala dalam rentang normal',
            ],
            'Motorik' => [
                'Dapat berjalan sendiri tanpa bantuan',
                'Dapat berlari dan melompat',
                'Dapat memegang pensil/krayon',
            ],
            'Bicara' => [
                'Dapat menyebutkan nama benda',
                'Dapat berbicara kalimat sederhana',
                'Dapat mengikuti instruksi sederhana',
            ],
        ],
        'remaja' => [
            'Antropometri' => [
                'Berat badan sesuai usia berdasarkan KMS',
                'Tinggi badan sesuai standar WHO',
                'IMT dalam rentang normal',
            ],
            'Motorik' => [
                'Koordinasi motorik kasar baik',
                'Koordinasi motorik halus baik',
            ],
            'Bicara' => [
                'Kemampuan komunikasi sesuai usia',
                'Dapat membaca dan menulis',
            ],
        ],
    ];

    public function run(): void
    {
        $this->faker = Faker::create('id_ID');
        $this->now = Carbon::now(); // 31 Oktober 2026
        $this->passwordHash = Hash::make('password');

        $this->command->info('Seeding data dummy realistis...');

        $posyandus = $this->seedPosyandus();
        $this->command->info('✓ Posyandus: ' . count($posyandus));

        [$admin, $bidans, $kaders] = $this->seedUsers($posyandus);
        $this->command->info('✓ Users: 1 admin + ' . count($bidans) . ' bidan + ' . count($kaders) . ' kader');

        $anaks = $this->seedAnaks($posyandus);
        $this->command->info('✓ Anaks: ' . count($anaks));

        $kunjungans = $this->seedKunjungans($posyandus, $kaders, $bidans);
        $this->command->info('✓ Kunjungans: ' . count($kunjungans));

        $pemeriksaans = $this->seedPemeriksaans($anaks, $kaders, $kunjungans, $posyandus);
        $this->command->info('✓ Pemeriksaans: ' . count($pemeriksaans));

        $this->seedHasilChecklists($pemeriksaans, $anaks);
        $this->command->info('✓ Hasil Checklists seeded');

        $this->seedValidasis($pemeriksaans, $bidans);
        $this->command->info('✓ Validasis seeded');

        $this->seedDiagnoses($pemeriksaans, $bidans);
        $this->command->info('✓ Diagnoses seeded');

        $this->seedTindakLanjuts($pemeriksaans, $bidans);
        $this->command->info('✓ Tindak Lanjuts seeded');

        $vaksins = $this->seedVaksins();
        $this->command->info('✓ Vaksins: ' . count($vaksins));

        $this->seedImunisasis($anaks, $vaksins, $kaders, $posyandus);
        $this->command->info('✓ Imunisasis seeded');

        $this->command->info('');
        $this->command->info('🎉 Semua data dummy berhasil di-seed!');
    }

    // ─── 1. POSYANDUS ────────────────────────────────────────────────

    private function seedPosyandus(): array
    {
        // Pastikan master wilayah asli sudah ter-seed
        if (Kalurahan::count() === 0 || Posyandu::whereNotNull('kalurahan_id')->count() === 0) {
            $this->call(WilayahSeeder::class);
        }

        $posyandus = [];
        foreach ($this->posyanduDefs as $def) {
            $kalurahan = Kalurahan::where('nama', $def['kelurahan'])->firstOrFail();

            $posyandu = Posyandu::with(['kalurahan', 'dusuns'])
                ->where('kalurahan_id', $kalurahan->id)
                ->where('nama_posyandu', $def['nama'])
                ->firstOrFail();

            // Isi metadata kontak/alamat & koordinat dummy sementara untuk 10 posyandu aktif
            $posyandu->update([
                'alamat'     => $def['alamat'],
                'no_telepon' => $def['no_telepon'],
                'nama_pic'   => $def['nama_pic'],
                'latitude'   => $def['latitude'] ?? null,
                'longitude'  => $def['longitude'] ?? null,
            ]);

            $posyandus[] = $posyandu->fresh(['kalurahan', 'dusuns']);
        }
        return $posyandus;
    }

    // ─── 2. USERS ────────────────────────────────────────────────────

    private function seedUsers(array $posyandus): array
    {
        // Admin
        $admin = User::updateOrCreate(
            ['email' => 'admin@dummy.test'],
            [
                'name'              => 'Agustina Widyastuti',
                'password'          => $this->passwordHash,
                'role'              => 'admin',
                'posyandu_id'       => null,
                'nik'               => '3404015501800001',
                'no_telepon'        => '081234500001',
                'alamat'            => 'Kantor Puskesmas Gamping 1, Ambarketawang, Gamping, Sleman',
                'status_aktif'      => 'aktif',
                'wilayah_kerja'     => 'Kecamatan Gamping',
                'tanggal_bergabung' => '2020-01-15',
            ]
        );

        // 3 Bidan
        $bidanDefs = [
            ['name' => 'Ratih Kumalasari',  'email' => 'bidan.ratih@dummy.test',  'nik' => '3404014502850002', 'no_telepon' => '081234500010', 'alamat' => 'Perum Griya Puri Asri Blok C-12, Ambarketawang', 'wilayah_kerja' => 'Ambarketawang & Balecatur', 'tanggal_bergabung' => '2019-03-01'],
            ['name' => 'Ningsih Pratiwi',   'email' => 'bidan.ningsih@dummy.test','nik' => '3404016703880003', 'no_telepon' => '081234500011', 'alamat' => 'Jl. Wates KM 6 No. 23, Ambarketawang',          'wilayah_kerja' => 'Ambarketawang',             'tanggal_bergabung' => '2021-07-15'],
            ['name' => 'Maryam Hidayati',   'email' => 'bidan.maryam@dummy.test', 'nik' => '3404017104900004', 'no_telepon' => '081234500012', 'alamat' => 'Jl. Wates KM 8 No. 45, Balecatur',              'wilayah_kerja' => 'Balecatur',                 'tanggal_bergabung' => '2022-01-10'],
        ];
        $bidans = [];
        foreach ($bidanDefs as $def) {
            $bidans[] = User::updateOrCreate(
                ['email' => $def['email']],
                array_merge($def, [
                    'password'     => $this->passwordHash,
                    'role'         => 'bidan',
                    'posyandu_id'  => null,
                    'status_aktif' => 'aktif',
                ])
            );
        }

        // 20 kader (2 per 10 posyandu aktif), 18 aktif + 2 tidak_aktif
        $kaderAssignment = [2, 2, 2, 2, 2, 2, 2, 2, 2, 2];
        $kaderNames = array_slice($this->namaPerempuan, 4); // skip first 4 used by admin/bidan
        $kaderIdx = 0;
        $kaders = [];
        $inactiveIndices = [7, 15]; // kader at these overall indices will be tidak_aktif

        foreach ($posyandus as $pIdx => $posyandu) {
            $count = $kaderAssignment[$pIdx];
            $kalNama = $posyandu->kalurahan?->nama ?? $this->posyanduDefs[$pIdx]['kelurahan'];
            $alamatWilayah = $posyandu->dusun ? ($posyandu->dusun . ', ' . $kalNama) : $kalNama;

            for ($i = 0; $i < $count; $i++) {
                $globalIdx = $kaderIdx;
                $namaKader = $kaderNames[$kaderIdx] ?? $this->faker->name('female');
                $emailSlug = strtolower(str_replace([' ', '.'], ['_', ''], $namaKader));
                $statusAktif = in_array($globalIdx, $inactiveIndices) ? 'tidak_aktif' : 'aktif';
                $tahunGabung = $this->faker->numberBetween(2021, 2025);
                $bulanGabung = $this->faker->numberBetween(1, 12);

                $kader = User::updateOrCreate(
                    ['email' => "kader.{$emailSlug}@dummy.test"],
                    [
                        'name'              => $namaKader,
                        'password'          => $this->passwordHash,
                        'role'              => 'kader',
                        'posyandu_id'       => $posyandu->id,
                        'nik'               => '34040' . str_pad($globalIdx + 10, 2, '0', STR_PAD_LEFT) . $this->faker->numerify('#########'),
                        'no_telepon'        => '08' . $this->faker->numerify('##########'),
                        'alamat'            => $alamatWilayah . ', Gamping, Sleman',
                        'status_aktif'      => $statusAktif,
                        'wilayah_kerja'     => $kalNama,
                        'tanggal_bergabung' => Carbon::create($tahunGabung, $bulanGabung, $this->faker->numberBetween(1, 28)),
                    ]
                );
                $kader->_posyandu_idx = $pIdx; // track which posyandu
                $kaders[] = $kader;
                $kaderIdx++;
            }
        }

        return [$admin, $bidans, $kaders];
    }

    // ─── 3. ANAKS ────────────────────────────────────────────────────

    private function seedAnaks(array $posyandus): array
    {
        // Distribute 120 anak across 10 active posyandu (12 each)
        $perPosyandu = [12, 12, 12, 12, 12, 12, 12, 12, 12, 12];
        $anaks = [];
        $namaIdx = 0;

        // Cache dusuns per kalurahan
        $dusunsByKalurahan = Dusun::all()->groupBy('kalurahan_id');

        // Age distribution targets: ~25 bayi, ~60 balita, ~32 remaja, 3 melewati_batas
        // We'll assign ages based on cumulative counts
        $ageSlots = [];
        for ($i = 0; $i < 25; $i++) $ageSlots[] = 'bayi';
        for ($i = 0; $i < 60; $i++) $ageSlots[] = 'balita';
        for ($i = 0; $i < 32; $i++) $ageSlots[] = 'remaja';
        for ($i = 0; $i < 3; $i++) $ageSlots[] = 'melewati_batas';
        shuffle($ageSlots);

        $slotIdx = 0;
        $bayiCount = 0;
        $balitaCount = 0;
        foreach ($posyandus as $pIdx => $posyandu) {
            $count = $perPosyandu[$pIdx];
            $kalurahan = $posyandu->kalurahan;
            $kel = $kalurahan->nama;

            // Tentukan kandidat dusun yang valid berdasarkan mode_posyandu
            if ($kalurahan->mode_posyandu === 'terikat_dusun') {
                $candidateDusuns = $posyandu->dusuns->values();
            } else {
                $candidateDusuns = ($dusunsByKalurahan->get($kalurahan->id) ?? collect())->values();
            }

            for ($i = 0; $i < $count; $i++) {
                $dusunObj = $candidateDusuns[$i % $candidateDusuns->count()];
                $dsn = $dusunObj->nama;

                $ageCategory = $ageSlots[$slotIdx] ?? 'balita';
                $slotIdx++;

                // Calculate birth date based on age category
                $usiaBulan = match ($ageCategory) {
                    'bayi'           => ($bayiCount++ < 12 ? ($bayiCount - 1) : $this->faker->numberBetween(0, 11)),
                    'balita'         => ($balitaCount++ === 0 ? 20 : $this->faker->numberBetween(12, 59)),
                    'remaja'         => $this->faker->numberBetween(60, 200),
                    'melewati_batas' => $this->faker->numberBetween(201, 240),
                };

                // Pastikan anak usia 6 dan 20 bulan persis di awal bulan agar diffInMonths presisi
                if ($usiaBulan === 6 || $usiaBulan === 20) {
                    $tanggalLahir = $this->now->copy()->subMonths($usiaBulan)->startOfDay();
                } else {
                    $tanggalLahir = $this->now->copy()->subMonths($usiaBulan)->subDays($this->faker->numberBetween(0, 20));
                }

                $namaAnak = $this->namaAnak[$namaIdx % count($this->namaAnak)];
                $namaOrtu = $this->namaOrangTua[$namaIdx % count($this->namaOrangTua)];
                $gender   = $this->namaGenderMap[$namaAnak] ?? 'Laki-laki';
                $namaIdx++;

                $anak = Anak::updateOrCreate(
                    ['nama' => $namaAnak, 'posyandu_id' => $posyandu->id],
                    [
                        'dusun_id'             => $dusunObj->id,
                        'jenis_kelamin'        => $gender,
                        'tanggal_lahir'        => $tanggalLahir,
                        'nama_orang_tua'       => $namaOrtu,
                        'no_telepon_orang_tua' => '08' . $this->faker->numerify('##########'),
                        'kelurahan'            => $kel,
                        'dusun'                => $dsn,
                        'rt'                   => str_pad($this->faker->numberBetween(1, 12), 3, '0', STR_PAD_LEFT),
                        'rw'                   => str_pad($this->faker->numberBetween(1, 6), 3, '0', STR_PAD_LEFT),
                    ]
                );
                $anak->_posyandu_idx = $pIdx;
                $anak->_age_category = $ageCategory;
                $anak->_usia_bulan_approx = $usiaBulan;
                $anaks[] = $anak;
            }
        }

        return $anaks;
    }

    // ─── 4. KUNJUNGANS ───────────────────────────────────────────────

    private function seedKunjungans(array $posyandus, array $kaders, array $bidans): array
    {
        $kunjungans = [];
        $months = [
            ['year' => 2026, 'month' => 8,  'status' => 'selesai'],     // Agustus
            ['year' => 2026, 'month' => 9,  'status' => 'selesai'],     // September
            ['year' => 2026, 'month' => 10, 'status' => 'selesai'],     // Oktober
            ['year' => 2026, 'month' => 11, 'status' => 'terjadwal'],   // November (future)
        ];

        // Group kaders by posyandu index
        $kadersByPosyandu = [];
        foreach ($kaders as $kader) {
            $kadersByPosyandu[$kader->_posyandu_idx][] = $kader;
        }

        // Uneven distribution: some kaders get many October visits, some get few/none
        // For October, we'll deliberately make it uneven
        foreach ($posyandus as $pIdx => $posyandu) {
            $posyanduKaders = $kadersByPosyandu[$pIdx] ?? [];
            $activeKaders = array_filter($posyanduKaders, fn($k) => $k->status_aktif === 'aktif');
            $activeKaders = array_values($activeKaders);

            if (empty($activeKaders)) continue;

            $bidanForPosyandu = $bidans[$pIdx % count($bidans)];

            foreach ($months as $mDef) {
                // 1-3 kunjungan per bulan per posyandu
                $numKunjungan = match ($mDef['month']) {
                    8  => $this->faker->numberBetween(1, 2),
                    9  => $this->faker->numberBetween(1, 3),
                    10 => $this->faker->numberBetween(2, 3), // more in October for varied data
                    11 => $this->faker->numberBetween(1, 2),
                    default => 1,
                };

                // For October, make uneven distribution
                if ($mDef['month'] === 10) {
                    if ($pIdx === 0) $numKunjungan = 3; // posyandu 0 kader gets many
                    if ($pIdx === 4) $numKunjungan = 1; // posyandu 4 kader gets few
                }

                for ($k = 0; $k < $numKunjungan; $k++) {
                    $day = $this->faker->numberBetween(1, 28);
                    $tanggal = Carbon::create($mDef['year'], $mDef['month'], $day);

                    // For uneven October distribution: cycle through kaders unevenly
                    if ($mDef['month'] === 10 && $pIdx === 0 && count($activeKaders) > 1) {
                        // First kader of posyandu 0 gets most visits
                        $selectedKader = ($k < 2) ? $activeKaders[0] : $activeKaders[1 % count($activeKaders)];
                    } else {
                        $selectedKader = $activeKaders[$k % count($activeKaders)];
                    }

                    $status = $mDef['status'];
                    if ($mDef['month'] === 10 && $day > 28) {
                        $status = 'berlangsung';
                    }

                    $lokasi = $posyandu->nama_lengkap;

                    $kunjungan = Kunjungan::updateOrCreate(
                        [
                            'posyandu_id'       => $posyandu->id,
                            'kader_id'          => $selectedKader->id,
                            'tanggal_kunjungan' => $tanggal,
                        ],
                        [
                            'bidan_id'     => $bidanForPosyandu->id,
                            'waktu_mulai'  => sprintf('%02d:00', $this->faker->numberBetween(8, 10)),
                            'waktu_selesai'=> sprintf('%02d:00', $this->faker->numberBetween(11, 13)),
                            'lokasi'       => $lokasi,
                            'keterangan'   => '[DUMMY] Kunjungan posyandu rutin bulanan ' . $lokasi,
                            'status'       => $status,
                        ]
                    );
                    $kunjungan->_posyandu_idx = $pIdx;
                    $kunjungan->_month = $mDef['month'];
                    $kunjungans[] = $kunjungan;
                }
            }
        }

        return $kunjungans;
    }

    // ─── 5. PEMERIKSAANS ─────────────────────────────────────────────

    private function seedPemeriksaans(array $anaks, array $kaders, array $kunjungans, array $posyandus): array
    {
        $pemeriksaans = [];

        // Group kunjungans by posyandu_idx and month
        $kunjunganMap = []; // [posyandu_idx][month] => [kunjungan, ...]
        foreach ($kunjungans as $kunj) {
            if ($kunj->_month === 11) continue; // skip November (future scheduled)
            $kunjunganMap[$kunj->_posyandu_idx][$kunj->_month][] = $kunj;
        }

        // Group kaders by posyandu index
        $kadersByPosyandu = [];
        foreach ($kaders as $kader) {
            $kadersByPosyandu[$kader->_posyandu_idx][] = $kader;
        }

        // Define posyandus with specific nutritional status profiles
        $redPosyandus = [6];     // Mawar (Balecatur): ada gizi buruk >= 2 anak / >= 10% (MERAH)
        $yellowPosyandus = [2, 7]; // Ambarsari (Ambarketawang) & Mekarsari (Balecatur): gizi kurang >= 20% (KUNING)
        $greenPosyandus = [0, 1, 5]; // Melati & Mawar (Ambarketawang), Melati (Balecatur): mayoritas normal (HIJAU)

        // Filter only dipantau children (age <= 200 months)
        $dipantauAnaks = array_filter($anaks, fn($a) => $a->_age_category !== 'melewati_batas');

        $anakPemeriksaanCount = 0;
        foreach ($dipantauAnaks as $anak) {
            $pIdx = $anak->_posyandu_idx;
            $usiaBulan = $anak->_usia_bulan_approx;

            // Determine status_gizi for latest pemeriksaan
            if (in_array($pIdx, $redPosyandus)) {
                // Higher rate of problems: ~40% kurang, ~25% buruk, ~35% normal -> Merah
                $latestGizi = $this->faker->randomElement(
                    array_merge(
                        array_fill(0, 35, 'normal'),
                        array_fill(0, 40, 'kurang'),
                        array_fill(0, 25, 'buruk')
                    )
                );
            } elseif (in_array($pIdx, $yellowPosyandus)) {
                // Warning rate: ~35% kurang, 0% buruk, ~65% normal -> Kuning
                $latestGizi = $this->faker->randomElement(
                    array_merge(
                        array_fill(0, 65, 'normal'),
                        array_fill(0, 35, 'kurang')
                    )
                );
            } elseif (in_array($pIdx, $greenPosyandus)) {
                // Almost all normal: 95% normal, 5% kurang, 0% buruk -> Hijau
                $latestGizi = $this->faker->randomElement(
                    array_merge(
                        array_fill(0, 95, 'normal'),
                        array_fill(0, 5, 'kurang')
                    )
                );
            } else {
                // Mixed: ~80% normal, ~15% kurang, ~5% buruk
                $latestGizi = $this->faker->randomElement(
                    array_merge(
                        array_fill(0, 80, 'normal'),
                        array_fill(0, 15, 'kurang'),
                        array_fill(0, 5, 'buruk')
                    )
                );
            }

            // Number of pemeriksaan per child: 1-3
            $numPemeriksaan = $this->faker->numberBetween(1, 3);

            // Months for pemeriksaan (Aug=8, Sep=9, Oct=10)
            $examMonths = match ($numPemeriksaan) {
                1 => [10],
                2 => $this->faker->randomElement([[8, 10], [9, 10]]),
                3 => [8, 9, 10],
            };

            $prevBB = null;
            $prevTB = null;

            foreach ($examMonths as $emIdx => $month) {
                $isLatest = ($month === max($examMonths));

                // Get status_gizi
                $statusGizi = $isLatest ? $latestGizi : 'normal'; // older exams mostly normal
                if (!$isLatest && $latestGizi !== 'normal') {
                    // If latest is problematic, prior may also show signs
                    $statusGizi = $this->faker->randomElement(['normal', 'normal', $latestGizi]);
                }

                // Get realistic anthropometric data
                [$bb, $tb, $lk, $lila] = $this->getAnthropometrics($usiaBulan, $statusGizi, $prevBB, $prevTB);
                $prevBB = $bb;
                $prevTB = $tb;

                // Klasifikasi kondisi mapped from status_gizi
                $klasifikasi = match ($statusGizi) {
                    'normal' => 'normal',
                    'kurang' => 'dalam_pemantauan',
                    'buruk'  => 'berisiko',
                };

                // Status validasi
                if ($month <= 9) {
                    // Aug-Sep: all disetujui except 2-3 ditolak
                    $statusValidasi = ($anakPemeriksaanCount < 3 && $this->faker->boolean(8))
                        ? 'ditolak' : 'disetujui';
                } else {
                    // October: ~12 menunggu, ~6 ditolak, rest disetujui
                    $rand = $this->faker->numberBetween(1, 100);
                    if ($rand <= 10) {
                        $statusValidasi = 'menunggu';
                    } elseif ($rand <= 15) {
                        $statusValidasi = 'ditolak';
                    } else {
                        $statusValidasi = 'disetujui';
                    }
                }

                // Find matching kunjungan
                $posKunjungans = $kunjunganMap[$pIdx][$month] ?? [];
                $kunjungan = !empty($posKunjungans)
                    ? $posKunjungans[array_rand($posKunjungans)]
                    : null;

                // Use kader from the kunjungan if possible
                $kaderId = $kunjungan
                    ? $kunjungan->kader_id
                    : ($kadersByPosyandu[$pIdx][0]->id ?? $kaders[0]->id);

                $day = $kunjungan
                    ? $kunjungan->tanggal_kunjungan->day
                    : $this->faker->numberBetween(1, 28);
                $hour = $this->faker->numberBetween(8, 12);
                $minute = $this->faker->numberBetween(0, 59);
                $tanggalPemeriksaan = Carbon::create(2026, $month, $day, $hour, $minute);

                $pemeriksaan = Pemeriksaan::updateOrCreate(
                    [
                        'anak_id'             => $anak->id,
                        'tanggal_pemeriksaan'  => $tanggalPemeriksaan,
                    ],
                    [
                        'kader_id'            => $kaderId,
                        'kunjungan_id'        => $kunjungan?->id,
                        'berat_badan'         => $bb,
                        'tinggi_badan'        => $tb,
                        'lingkar_kepala'      => $lk,
                        'lila'                => $lila,
                        'status_validasi'     => $statusValidasi,
                        'klasifikasi_kondisi' => $klasifikasi,
                        'status_gizi'         => $statusGizi,
                    ]
                );
                $pemeriksaan->_status_gizi = $statusGizi;
                $pemeriksaan->_status_validasi = $statusValidasi;
                $pemeriksaan->_posyandu_idx = $pIdx;
                $pemeriksaan->_usia_bulan = $usiaBulan;
                $pemeriksaan->_age_category = $anak->_age_category;
                $pemeriksaan->_is_latest = $isLatest;
                $pemeriksaan->_month = $month;
                $pemeriksaans[] = $pemeriksaan;
                $anakPemeriksaanCount++;
            }
        }

        return $pemeriksaans;
    }

    /**
     * Generate realistic anthropometric data based on age and nutritional status.
     */
    private function getAnthropometrics(int $usiaBulan, string $statusGizi, ?float $prevBB, ?float $prevTB): array
    {
        // Normal ranges by age group
        $ranges = match (true) {
            $usiaBulan <= 11  => ['bb' => [3.3, 10.0],   'tb' => [50.0, 76.0],  'lk' => [34.0, 46.0],  'lila' => [10.0, 14.0]],
            $usiaBulan <= 23  => ['bb' => [8.0, 12.0],   'tb' => [71.0, 87.0],  'lk' => [43.0, 48.0],  'lila' => [13.0, 16.0]],
            $usiaBulan <= 35  => ['bb' => [10.0, 14.0],  'tb' => [82.0, 95.0],  'lk' => [46.0, 50.0],  'lila' => [14.0, 17.0]],
            $usiaBulan <= 59  => ['bb' => [12.0, 19.0],  'tb' => [92.0, 110.0], 'lk' => [48.0, 52.0],  'lila' => [15.0, 18.0]],
            $usiaBulan <= 107 => ['bb' => [16.0, 30.0],  'tb' => [105.0, 135.0],'lk' => null,           'lila' => [16.0, 22.0]],
            $usiaBulan <= 155 => ['bb' => [24.0, 50.0],  'tb' => [126.0, 160.0],'lk' => null,           'lila' => [18.0, 26.0]],
            default           => ['bb' => [38.0, 70.0],  'tb' => [148.0, 176.0],'lk' => null,           'lila' => [20.0, 30.0]],
        };

        // Position within range (0.0 - 1.0)
        $position = $this->faker->randomFloat(2, 0.3, 0.7);

        $bbMin = $ranges['bb'][0];
        $bbMax = $ranges['bb'][1];
        $tbMin = $ranges['tb'][0];
        $tbMax = $ranges['tb'][1];

        $bb = round($bbMin + ($bbMax - $bbMin) * $position, 2);
        $tb = round($tbMin + ($tbMax - $tbMin) * $position, 2);

        // Apply nutritional status modifier
        if ($statusGizi === 'kurang') {
            $reduction = $this->faker->randomFloat(2, 0.05, 0.12); // 5-12% lower
            $bb = round($bb * (1 - $reduction), 2);
            $tb = round($tb * (1 - $reduction * 0.5), 2); // TB less affected
        } elseif ($statusGizi === 'buruk') {
            $reduction = $this->faker->randomFloat(2, 0.15, 0.25); // >15% lower
            $bb = round($bb * (1 - $reduction), 2);
            $tb = round($tb * (1 - $reduction * 0.6), 2);
        }

        // Ensure progressive growth (not decreasing from previous)
        if ($prevBB !== null && $bb < $prevBB) {
            $bb = round($prevBB + $this->faker->randomFloat(2, 0.1, 0.5), 2);
        }
        if ($prevTB !== null && $tb < $prevTB) {
            $tb = round($prevTB + $this->faker->randomFloat(2, 0.2, 1.0), 2);
        }

        // Clamp to max
        $bb = min($bb, $bbMax);
        $tb = min($tb, $tbMax);

        // Lingkar kepala only for <60 months
        $lk = null;
        if ($ranges['lk'] !== null) {
            $lk = round($ranges['lk'][0] + ($ranges['lk'][1] - $ranges['lk'][0]) * $position, 2);
        }

        // LILA
        $lila = round($ranges['lila'][0] + ($ranges['lila'][1] - $ranges['lila'][0]) * $position, 2);

        return [$bb, $tb, $lk, $lila];
    }

    // ─── 6. HASIL CHECKLISTS ─────────────────────────────────────────

    private function seedHasilChecklists(array $pemeriksaans, array $anaks): void
    {
        // Index anaks by id for lookup
        $anakMap = [];
        foreach ($anaks as $a) {
            $anakMap[$a->id] = $a;
        }

        foreach ($pemeriksaans as $pem) {
            $ageCategory = $pem->_age_category ?? 'balita';
            $isProblematic = $pem->_status_gizi !== 'normal';
            $questions = $this->checklistByAge[$ageCategory] ?? $this->checklistByAge['balita'];

            // 3-4 questions per pemeriksaan
            $allQuestions = [];
            foreach ($questions as $kategori => $pertanyaans) {
                foreach ($pertanyaans as $pertanyaan) {
                    $allQuestions[] = ['kategori' => $kategori, 'pertanyaan' => $pertanyaan];
                }
            }
            $selected = array_slice($allQuestions, 0, $this->faker->numberBetween(3, 4));

            foreach ($selected as $q) {
                // Problematic children more likely to have 'tidak'
                if ($isProblematic) {
                    $hasil = $this->faker->randomElement(['ya', 'tidak', 'tidak', 'tidak']);
                } else {
                    $hasil = $this->faker->randomElement(['ya', 'ya', 'ya', 'tidak']);
                }

                $catatan = null;
                if ($hasil === 'tidak') {
                    $catatan = match ($q['kategori']) {
                        'Antropometri' => $this->faker->randomElement([
                            'Perlu pemantauan lanjut di bulan berikutnya',
                            'Belum sesuai standar usia, dirujuk untuk edukasi gizi',
                            'Tren menurun dari bulan sebelumnya',
                        ]),
                        'Motorik' => $this->faker->randomElement([
                            'Perkembangan motorik sedikit terlambat',
                            'Perlu stimulasi lebih dari orang tua',
                            'Belum sesuai milestone usia',
                        ]),
                        'Bicara' => $this->faker->randomElement([
                            'Kemampuan bicara belum sesuai usia',
                            'Perlu pemantauan dan stimulasi komunikasi',
                            'Disarankan lebih sering diajak berkomunikasi',
                        ]),
                        default => 'Perlu perhatian lebih',
                    };
                }

                HasilChecklist::updateOrCreate(
                    [
                        'pemeriksaan_id' => $pem->id,
                        'kategori'       => $q['kategori'],
                        'pertanyaan'     => $q['pertanyaan'],
                    ],
                    [
                        'hasil'   => $hasil,
                        'catatan' => $catatan,
                    ]
                );
            }
        }
    }

    // ─── 7. VALIDASIS ────────────────────────────────────────────────

    private function seedValidasis(array $pemeriksaans, array $bidans): void
    {
        $rejectionReasons = [
            'Tinggi badan tidak sesuai data sebelumnya, mohon ukur ulang',
            'Berat badan terlihat tidak konsisten dengan pengukuran sebelumnya',
            'Data lingkar kepala perlu verifikasi ulang',
            'Foto dokumentasi kurang jelas, mohon lampirkan ulang',
            'Tanggal pemeriksaan tidak sesuai dengan jadwal kunjungan',
            'Data LILA perlu konfirmasi, angka terlalu jauh dari pengukuran terakhir',
        ];

        foreach ($pemeriksaans as $pem) {
            if ($pem->_status_validasi === 'menunggu') continue;

            $bidan = $bidans[$pem->_posyandu_idx % count($bidans)];
            $statusVal = ($pem->_status_validasi === 'disetujui') ? 'disetujui' : 'ditolak';
            $catatan = ($statusVal === 'ditolak')
                ? $this->faker->randomElement($rejectionReasons)
                : 'Data pemeriksaan sudah sesuai dan divalidasi';

            $tanggalValidasi = Carbon::create(2026, $pem->_month, min($this->faker->numberBetween(
                $pem->tanggal_pemeriksaan->day, 28
            ) + 1, 28), $this->faker->numberBetween(14, 17), $this->faker->numberBetween(0, 59));

            Validasi::updateOrCreate(
                ['pemeriksaan_id' => $pem->id],
                [
                    'bidan_id'          => $bidan->id,
                    'status'            => $statusVal,
                    'catatan'           => $catatan,
                    'tanggal_validasi'  => $tanggalValidasi,
                ]
            );
        }
    }

    // ─── 8. DIAGNOSES ────────────────────────────────────────────────

    private function seedDiagnoses(array $pemeriksaans, array $bidans): void
    {
        $catatanSehat = [
            'Anak dalam kondisi sehat, pertumbuhan sesuai usia',
            'Tumbuh kembang baik, lanjutkan pola makan bergizi',
            'Kondisi kesehatan baik, berat dan tinggi badan sesuai standar',
        ];
        $catatanKurangGizi = [
            'Berat badan di bawah standar usia, perlu pemantauan gizi intensif',
            'Status gizi kurang, disarankan pemberian makanan tambahan (PMT)',
            'Perlu edukasi gizi kepada orang tua dan pemberian suplementasi',
        ];
        $catatanPerluPenanganan = [
            'Status gizi buruk, perlu rujukan ke fasilitas kesehatan tingkat lanjut',
            'Berat badan jauh di bawah standar, kondisi memerlukan penanganan medis segera',
            'Gizi buruk dengan tanda klinis, segera rujuk ke Puskesmas untuk pemulihan',
        ];

        $gawatUsed = false;

        foreach ($pemeriksaans as $pem) {
            if ($pem->_status_validasi !== 'disetujui') continue;

            $bidan = $bidans[$pem->_posyandu_idx % count($bidans)];

            $statusDiagnosis = match ($pem->_status_gizi) {
                'normal' => 'sehat',
                'kurang' => 'kurang_gizi',
                'buruk'  => 'perlu_penanganan',
            };

            // One case of kondisi_gawat for severe malnutrition
            if ($pem->_status_gizi === 'buruk' && !$gawatUsed && $pem->_is_latest) {
                $statusDiagnosis = 'kondisi_gawat';
                $gawatUsed = true;
            }

            $catatan = match ($statusDiagnosis) {
                'sehat'             => $this->faker->randomElement($catatanSehat),
                'kurang_gizi'       => $this->faker->randomElement($catatanKurangGizi),
                'perlu_penanganan'  => $this->faker->randomElement($catatanPerluPenanganan),
                'kondisi_gawat'     => 'Kondisi gawat: gizi buruk dengan komplikasi. Rujuk segera ke RS Sardjito untuk perawatan intensif.',
                default             => 'Diagnosis tercatat',
            };

            $day = min($pem->tanggal_pemeriksaan->day + $this->faker->numberBetween(1, 3), 28);
            $tanggalDiagnosis = Carbon::create(2026, $pem->_month, $day, $this->faker->numberBetween(9, 16), $this->faker->numberBetween(0, 59));

            Diagnosis::updateOrCreate(
                ['pemeriksaan_id' => $pem->id],
                [
                    'bidan_id'          => $bidan->id,
                    'status'            => $statusDiagnosis,
                    'catatan'           => $catatan,
                    'tanggal_diagnosis' => $tanggalDiagnosis,
                ]
            );
        }
    }

    // ─── 9. TINDAK LANJUTS ───────────────────────────────────────────

    private function seedTindakLanjuts(array $pemeriksaans, array $bidans): void
    {
        $jenisTindakMap = [
            'kurang' => ['Pemberian PMT', 'Konseling Gizi', 'Pemantauan Rutin'],
            'buruk'  => ['Rujukan Puskesmas', 'Pemberian PMT', 'Konseling Gizi', 'Rujukan RS'],
        ];

        $keteranganMap = [
            'Pemberian PMT'     => ['Pemberian makanan tambahan berupa biskuit MP-ASI dan susu formula', 'PMT pemulihan selama 90 hari berupa makanan lokal bergizi', 'Pemberian paket PMT mingguan selama 3 bulan'],
            'Konseling Gizi'    => ['Edukasi pola makan bergizi seimbang kepada ibu', 'Konseling menu makanan sesuai usia anak', 'Penyuluhan tentang pentingnya ASI eksklusif dan MPASI bergizi'],
            'Pemantauan Rutin'  => ['Pemantauan berat badan setiap 2 minggu', 'Kunjungan rumah bulanan untuk memantau asupan gizi', 'Penimbangan rutin di posyandu setiap bulan'],
            'Rujukan Puskesmas' => ['Rujuk ke Puskesmas Gamping 1 untuk pemeriksaan lebih lanjut', 'Konsultasi dengan dokter gizi di Puskesmas', 'Pemeriksaan laboratorium darah lengkap di Puskesmas'],
            'Rujukan RS'        => ['Rujuk ke RS Sardjito untuk perawatan gizi buruk', 'Rujuk ke Poli Anak RS untuk pemeriksaan komprehensif'],
        ];

        $catatanKlinisMap = [
            'kurang' => [
                'Anak tampak kurus, tidak ada edema. Nafsu makan menurun menurut ibu. Perlu pemberian PMT dan konseling gizi.',
                'BB/U di bawah -2 SD. Anak aktif namun asupan makan tidak adekuat. Rencana PMT dan edukasi gizi orang tua.',
                'Status gizi kurang, turgor kulit masih baik. Disarankan pemberian makanan frekuensi sering porsi kecil.',
            ],
            'buruk' => [
                'Anak tampak sangat kurus, mata cekung, turgor kulit menurun. BB/U di bawah -3 SD. Perlu rujukan segera.',
                'Gizi buruk tanpa komplikasi. Anak masih mau makan dan minum. Pemberian F-75 dan F-100 di Puskesmas.',
                'BB/U di bawah -3 SD dengan tanda klinis marasmus. Rujuk ke fasilitas kesehatan tingkat lanjut.',
            ],
        ];

        foreach ($pemeriksaans as $pem) {
            // Only for disetujui with kurang/buruk gizi
            if ($pem->_status_validasi !== 'disetujui') continue;
            if ($pem->_status_gizi === 'normal') continue;

            $bidan = $bidans[$pem->_posyandu_idx % count($bidans)];
            $giziLevel = $pem->_status_gizi; // 'kurang' or 'buruk'

            $jenisList = $jenisTindakMap[$giziLevel];
            $jenis = $this->faker->randomElement($jenisList);

            $keterangan = $this->faker->randomElement($keteranganMap[$jenis] ?? ['Tindak lanjut sesuai hasil pemeriksaan']);
            $catatanKlinis = $this->faker->randomElement($catatanKlinisMap[$giziLevel]);

            // Tanggal rencana: some in past, some in future
            $baseDay = $pem->tanggal_pemeriksaan->day;
            $rencanaOffset = $this->faker->numberBetween(7, 45);
            $tanggalRencana = $pem->tanggal_pemeriksaan->copy()->addDays($rencanaOffset);

            // Status based on whether rencana is past or future
            if ($tanggalRencana->lte($this->now)) {
                $status = $this->faker->randomElement(['selesai', 'selesai', 'berjalan']);
                $tanggalSelesai = ($status === 'selesai')
                    ? $tanggalRencana->copy()->addDays($this->faker->numberBetween(0, 5))
                    : null;
            } else {
                $status = $this->faker->randomElement(['direncanakan', 'direncanakan', 'berjalan']);
                $tanggalSelesai = null;
            }

            TindakLanjut::updateOrCreate(
                [
                    'pemeriksaan_id' => $pem->id,
                    'bidan_id'       => $bidan->id,
                ],
                [
                    'jenis_tindak_lanjut' => $jenis,
                    'keterangan'          => $keterangan,
                    'catatan_klinis'      => $catatanKlinis,
                    'tanggal_rencana'     => $tanggalRencana,
                    'status'              => $status,
                    'tanggal_selesai'     => $tanggalSelesai,
                ]
            );
        }
    }

    // ─── 10. VAKSINS ─────────────────────────────────────────────────

    private function seedVaksins(): array
    {
        $vaksins = [];
        foreach ($this->vaksinMaster as $v) {
            $vaksins[] = Vaksin::updateOrCreate(
                ['nama' => $v['nama']],
                [
                    'jenis'           => $v['jenis'],
                    'usia_ideal_bulan' => $v['usia_ideal_bulan'],
                    'usia_maks_bulan'  => $v['usia_maks_bulan'],
                    'keterangan'      => $v['keterangan'],
                ]
            );
        }
        return $vaksins;
    }

    // ─── 11. IMUNISASIS ──────────────────────────────────────────────

    private function seedImunisasis(array $anaks, array $vaksins, array $kaders, array $posyandus): void
    {
        // 1. Bersihkan seluruh data imunisasi milik anak dummy sebelumnya (termasuk catatan manual demam 38.5C dll)
        $dummyPosyanduIds = array_map(fn($p) => $p->id, $posyandus);
        $dummyAnakIds = Anak::whereIn('posyandu_id', $dummyPosyanduIds)->pluck('id');
        Imunisasi::whereIn('anak_id', $dummyAnakIds)->delete();

        // Group active kaders by posyandu index
        $kadersByPosyandu = [];
        foreach ($kaders as $kader) {
            if ($kader->status_aktif === 'aktif') {
                $kadersByPosyandu[$kader->_posyandu_idx][] = $kader;
            }
        }

        // Urutkan seluruh vaksin berdasarkan usia_ideal_bulan ascending, lalu id ascending
        usort($vaksins, function ($a, $b) {
            if ($a->usia_ideal_bulan === $b->usia_ideal_bulan) {
                return $a->id <=> $b->id;
            }
            return $a->usia_ideal_bulan <=> $b->usia_ideal_bulan;
        });

        $vaksinWajib = array_values(array_filter($vaksins, fn($v) => $v->jenis === 'wajib'));
        $vaksinAnjuran = array_values(array_filter($vaksins, fn($v) => $v->jenis === 'anjuran'));

        // Aturan 5: Peta dosis sebelumnya untuk menjaga urutan dosis logis
        $predecessorMap = [
            'Polio Tetes (OPV) 2'          => 'Polio Tetes (OPV) 1',
            'Polio Tetes (OPV) 3'          => 'Polio Tetes (OPV) 2',
            'Polio Tetes (OPV) 4'          => 'Polio Tetes (OPV) 3',
            'DPT-HB-Hib 2'                => 'DPT-HB-Hib 1',
            'DPT-HB-Hib 3'                => 'DPT-HB-Hib 2',
            'DPT-HB-Hib Lanjutan'          => 'DPT-HB-Hib 3',
            'Campak-Rubella (MR) Lanjutan' => 'Campak-Rubella (MR) 1',
        ];

        // Aturan 3: Alasan realistis untuk status 'ditunda'
        $alasanDitundaList = [
            'Anak sedang demam',
            'Anak sedang batuk pilek',
            'Anak baru sembuh dari sakit',
            'Orang tua belum membawa anak',
            'Stok vaksin habis saat kunjungan',
        ];

        // Hitung usia setiap anak saat ini dalam bulan persis
        $youngAnaks = [];
        $olderAnaks = [];
        foreach ($anaks as $anak) {
            $usia = (int) $anak->tanggal_lahir->diffInMonths($this->now);
            $anak->_usia_calc = $usia;
            if ($usia <= 24) {
                $youngAnaks[] = $anak;
            } else {
                $olderAnaks[] = $anak;
            }
        }

        // Aturan 4: Kondisi 'terlewat' (status 'belum' dan usia > usia_ideal_bulan + 1)
        // hanya untuk sekitar 15% anak usia 0-24 bulan, dan paling banyak 2 vaksin per anak.
        $targetMissedYoungCount = (int) round(count($youngAnaks) * 0.15);

        // Hanya anak usia >= 3 bulan yang memenuhi syarat memiliki vaksin wajib terlewat
        $eligibleYoung = array_filter($youngAnaks, function ($a) {
            return $a->_usia_calc >= 3;
        });

        // Amankan sampel 1 anak usia 6 bulan dan 1 anak usia 20 bulan agar riwayatnya rapi untuk verifikasi
        $sample6bln = null;
        $sample20bln = null;
        foreach ($youngAnaks as $ya) {
            if ($ya->_usia_calc === 6 && !$sample6bln) $sample6bln = $ya;
            if ($ya->_usia_calc === 20 && !$sample20bln) $sample20bln = $ya;
        }

        $sampleIds = array_filter([$sample6bln?->id, $sample20bln?->id]);
        $eligibleForMissed = array_filter($eligibleYoung, fn($a) => !in_array($a->id, $sampleIds));
        $eligibleIds = array_values(array_map(fn($a) => $a->id, $eligibleForMissed));
        shuffle($eligibleIds);

        $missedYoungChildIds = array_slice($eligibleIds, 0, $targetMissedYoungCount);

        // Pilih 2-3 anak usia 0-24 bulan (di luar missed & sample) untuk status 'ditunda'
        $remainingIds = array_values(array_diff($eligibleIds, $missedYoungChildIds));
        $delayedYoungChildIds = array_slice($remainingIds, 0, min(3, count($remainingIds)));

        // Aturan 6: Anak > 24 bulan: seluruh vaksin wajib 'sudah', kecuali 1-2 anak sebagai contoh terlewat
        $olderChildIds = array_values(array_map(fn($a) => $a->id, $olderAnaks));
        shuffle($olderChildIds);
        $missedOlderChildIds = array_slice($olderChildIds, 0, min(2, count($olderChildIds)));

        foreach ($anaks as $anak) {
            $usia = $anak->_usia_calc;
            $pIdx = $anak->_posyandu_idx;
            $posyanduKaders = $kadersByPosyandu[$pIdx] ?? [];
            if (empty($posyanduKaders)) {
                $activeKaders = array_filter($kaders, fn($k) => $k->status_aktif === 'aktif');
                $posyanduKaders = array_values($activeKaders);
            }

            $isYoung = ($usia <= 24);
            $isMissedYoung = in_array($anak->id, $missedYoungChildIds);
            $isDelayedYoung = in_array($anak->id, $delayedYoungChildIds);
            $isMissedOlder = in_array($anak->id, $missedOlderChildIds);

            // Tentukan vaksin spesifik yang dilewati jika anak terpilih missed (maksimal 2)
            $targetedMissedVaksinIds = [];
            if ($isMissedYoung) {
                $overdueWajib = array_filter($vaksinWajib, fn($v) => $usia > $v->usia_ideal_bulan + 1);

                // Cari vaksin yang tidak memiliki dosis lanjutan yang overdue (terminal overdue)
                $terminalOverdue = [];
                foreach ($overdueWajib as $v) {
                    $hasSuccessor = false;
                    foreach ($overdueWajib as $v2) {
                        if (($predecessorMap[$v2->nama] ?? null) === $v->nama) {
                            $hasSuccessor = true;
                            break;
                        }
                    }
                    if (!$hasSuccessor) {
                        $terminalOverdue[] = $v;
                    }
                }

                $numToMiss = $this->faker->randomElement([1, 2]);
                if (count($terminalOverdue) >= 2 && $numToMiss === 2) {
                    $picked = $this->faker->randomElements($terminalOverdue, 2);
                    $targetedMissedVaksinIds = array_map(fn($v) => $v->id, $picked);
                } elseif (!empty($terminalOverdue)) {
                    $picked = $this->faker->randomElement($terminalOverdue);
                    $targetedMissedVaksinIds = [$picked->id];
                }
            } elseif ($isMissedOlder) {
                // Untuk anak > 24 bulan: pilih 1 vaksin booster terakhir (MR Lanjutan atau DPT-HB-Hib Lanjutan)
                $boosterVaksins = array_filter($vaksinWajib, fn($v) => in_array($v->nama, ['Campak-Rubella (MR) Lanjutan', 'DPT-HB-Hib Lanjutan']));
                if (!empty($boosterVaksins)) {
                    $picked = $this->faker->randomElement($boosterVaksins);
                    $targetedMissedVaksinIds = [$picked->id];
                }
            }

            // Tentukan 1 vaksin yang ditunda jika anak terpilih delayed
            $targetedDelayedVaksinId = null;
            if ($isDelayedYoung) {
                // Pilih vaksin wajib yang sudah waktunya (usia >= usia_ideal_bulan) dan belum lewat lama
                $dueWajib = array_filter($vaksinWajib, fn($v) => $usia >= $v->usia_ideal_bulan && !in_array($v->id, $targetedMissedVaksinIds));
                if (!empty($dueWajib)) {
                    // Ambil yang usianya paling mendekati usia anak saat ini
                    usort($dueWajib, fn($a, $b) => $b->usia_ideal_bulan <=> $a->usia_ideal_bulan);
                    $targetedDelayedVaksinId = $dueWajib[0]->id;
                }
            }

            $vaksinStatusMap = [];
            $vaksinDateMap = [];

            foreach ($vaksins as $vaksin) {
                $kader = !empty($posyanduKaders) ? $this->faker->randomElement($posyanduKaders) : null;
                $usiaIdeal = (int) $vaksin->usia_ideal_bulan;
                $isWajib = ($vaksin->jenis === 'wajib');
                $namaVaksin = $vaksin->nama;

                // ATURAN 1: Vaksin hanya boleh berstatus 'sudah' atau 'ditunda' jika usia anak SAAT INI >= usia_ideal_bulan.
                // Vaksin dengan usia_ideal_bulan di atas usia anak harus berstatus 'belum' (belum waktunya).
                if ($usia < $usiaIdeal) {
                    $status = 'belum';
                    $tanggalPemberian = null;
                    $alasan = null;
                    $kaderId = null;

                    $vaksinStatusMap[$namaVaksin] = $status;
                    $this->saveImunisasi($anak->id, $vaksin->id, $kaderId, $tanggalPemberian, $status, $alasan);
                    continue;
                }

                // Cek status dosis sebelumnya (ATURAN 5: dosis 2 tidak boleh 'sudah' kalau dosis 1 'belum')
                $predecessorName = $predecessorMap[$namaVaksin] ?? null;
                $predecessorIsSudah = true;
                $prevDate = null;
                if ($predecessorName) {
                    $prevStatus = $vaksinStatusMap[$predecessorName] ?? 'belum';
                    $predecessorIsSudah = ($prevStatus === 'sudah');
                    $prevDate = $vaksinDateMap[$predecessorName] ?? null;
                }

                // Logika penentuan status vaksin
                if (in_array($vaksin->id, $targetedMissedVaksinIds)) {
                    // Vaksin terlewat (ATURAN 4)
                    $status = 'belum';
                    $tanggalPemberian = null;
                    $alasan = null;
                    $kaderId = null;
                } elseif ($vaksin->id === $targetedDelayedVaksinId && $predecessorIsSudah) {
                    // Vaksin ditunda (ATURAN 3: usia >= usia_ideal_bulan dengan alasan realistis)
                    $status = 'ditunda';
                    $tanggalPemberian = null;
                    $alasan = $this->faker->randomElement($alasanDitundaList);
                    $kaderId = null;
                } elseif (!$predecessorIsSudah) {
                    // ATURAN 5: dosis sebelumnya belum 'sudah', maka dosis ini harus 'belum'
                    $status = 'belum';
                    $tanggalPemberian = null;
                    $alasan = null;
                    $kaderId = null;
                } elseif ($isWajib) {
                    // Vaksin wajib diberikan tepat waktu (ATURAN 2)
                    $status = 'sudah';
                    $tanggalPemberian = $this->generateTanggalPemberian($anak->tanggal_lahir, $usiaIdeal, $prevDate);
                    $alasan = null;
                    $kaderId = $kader ? $kader->id : null;
                    $vaksinDateMap[$namaVaksin] = $tanggalPemberian;
                } else {
                    // Vaksin anjuran: diberikan sebagian saja jika usia memenuhi
                    $giveAnjuran = $isYoung
                        ? ($namaVaksin === 'Influenza' && $usia >= 6 && $this->faker->boolean(25))
                        : $this->faker->boolean(30);

                    if ($giveAnjuran) {
                        $status = 'sudah';
                        $tanggalPemberian = $this->generateTanggalPemberian($anak->tanggal_lahir, $usiaIdeal, null);
                        $alasan = null;
                        $kaderId = $kader ? $kader->id : null;
                        $vaksinDateMap[$namaVaksin] = $tanggalPemberian;
                    } else {
                        $status = 'belum';
                        $tanggalPemberian = null;
                        $alasan = null;
                        $kaderId = null;
                    }
                }

                $vaksinStatusMap[$namaVaksin] = $status;
                $this->saveImunisasi($anak->id, $vaksin->id, $kaderId, $tanggalPemberian, $status, $alasan);
            }
        }
    }

    /**
     * Menghasilkan tanggal pemberian vaksin yang realistis (ATURAN 2).
     * Harus jatuh antara (tanggal_lahir + usia_ideal_bulan) dan (tanggal_lahir + usia_ideal_bulan + 2 bulan),
     * serta tidak boleh di masa depan atau sebelum tanggal lahir.
     */
    private function generateTanggalPemberian(Carbon $tanggalLahir, int $usiaIdealBulan, ?Carbon $prevDate = null): Carbon
    {
        $startWindow = $tanggalLahir->copy()->addMonths($usiaIdealBulan);
        if ($startWindow->lt($tanggalLahir)) {
            $startWindow = $tanggalLahir->copy();
        }

        $endWindow = $tanggalLahir->copy()->addMonths($usiaIdealBulan + 2);

        // Jika ada dosis sebelumnya, tanggal pemberian tidak boleh sebelum dosis sebelumnya + 14 hari
        if ($prevDate && $startWindow->lte($prevDate)) {
            $startWindow = $prevDate->copy()->addDays(14);
            if ($endWindow->lt($startWindow)) {
                $endWindow = $startWindow->copy()->addDays(14);
            }
        }

        // Tidak boleh di masa depan
        if ($endWindow->gt($this->now)) {
            $endWindow = $this->now->copy();
        }
        if ($startWindow->gt($this->now)) {
            $startWindow = $this->now->copy();
        }

        $diffDays = $startWindow->diffInDays($endWindow);
        $tgl = $startWindow->copy()->addDays($diffDays > 0 ? $this->faker->numberBetween(0, $diffDays) : 0);

        // Pengaman absolut: tidak boleh sebelum tanggal lahir atau setelah hari ini
        if ($tgl->lt($tanggalLahir)) {
            $tgl = $tanggalLahir->copy();
        }
        if ($tgl->gt($this->now)) {
            $tgl = $this->now->copy();
        }

        return $tgl;
    }

    private function saveImunisasi(int $anakId, int $vaksinId, ?int $kaderId, ?Carbon $tanggalPemberian, string $status, ?string $alasan): void
    {
        Imunisasi::updateOrCreate(
            [
                'anak_id'   => $anakId,
                'vaksin_id' => $vaksinId,
            ],
            [
                'kader_id'          => $kaderId,
                'tanggal_pemberian' => $tanggalPemberian,
                'status'            => $status,
                'alasan'            => $alasan,
            ]
        );
    }
}
