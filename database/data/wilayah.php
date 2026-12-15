<?php

/**
 * Data Master Wilayah Asli Puskesmas Gamping 1 (Kecamatan Gamping, Kabupaten Sleman).
 * Sumber: Formulir resmi Puskesmas Gamping 1.
 *
 * Struktur:
 * - Ambarketawang: mode_posyandu = 'bebas' (13 dusun, 24 posyandu).
 *   Relasi dusun-posyandu hanya disimpan sebagai informasi untuk posyandu yang
 *   keterangan wilayahnya berupa nama dusun, TANPA mengunci pilihan.
 * - Balecatur: mode_posyandu = 'terikat_dusun' (26 dusun, 25 posyandu).
 *   Setiap dusun terikat tepat ke satu posyandu (Mawar melayani Jatisawit & Temuwuh Kidul).
 *
 * Total: 2 kalurahan, 39 dusun, 49 posyandu.
 * Catatan: Nama posyandu TIDAK unik antar kalurahan (Melati & Mawar ada di keduanya).
 * Jangan menyamakan "Mekar Sari" (Ambarketawang) dengan "Mekarsari" (Balecatur).
 */

return [
    [
        'nama' => 'Ambarketawang',
        'mode_posyandu' => 'bebas',
        'dusuns' => [
            'Mejing Lor',
            'Mejing Wetan',
            'Mejing Kidul',
            'Gamping Lor',
            'Gamping Tengah',
            'Gamping Kidul',
            'Patukan',
            'Bodeh',
            'Tlogo',
            'Depok',
            'Kalimanjung',
            'Mancasan',
            'Watulangkah',
        ],
        'posyandus' => [
            ['nama' => 'Matahari 1',    'keterangan_wilayah' => 'RW 01'],
            ['nama' => 'Matahari 2',    'keterangan_wilayah' => 'RW 02'],
            ['nama' => 'Matahari 3',    'keterangan_wilayah' => 'RW 03'],
            ['nama' => 'GKP',           'keterangan_wilayah' => 'RW 38'],
            ['nama' => 'Mustika Bunda', 'keterangan_wilayah' => 'RW 04, 06, 07'],
            ['nama' => 'Darusalam',     'keterangan_wilayah' => 'RW 05'],
            ['nama' => 'Balita Ria',    'keterangan_wilayah' => 'Mejing Kidul'],
            ['nama' => 'Ambarsari',     'keterangan_wilayah' => 'Gamping Lor'],
            ['nama' => 'Wirastri',      'keterangan_wilayah' => 'RW 14'],
            ['nama' => 'Semangat',      'keterangan_wilayah' => 'RW 15'],
            ['nama' => 'Giri Seto',     'keterangan_wilayah' => 'RW 16'],
            ['nama' => 'Lestari',       'keterangan_wilayah' => 'RW 17'],
            ['nama' => 'Hati Murni',    'keterangan_wilayah' => 'RW 18'],
            ['nama' => 'Pertiwi',       'keterangan_wilayah' => 'RW 19'],
            ['nama' => 'Tirtosari',     'keterangan_wilayah' => 'Patukan'],
            ['nama' => 'Puspa Indah',   'keterangan_wilayah' => 'Bodeh'],
            ['nama' => 'Taman Balita',  'keterangan_wilayah' => 'RW 27'],
            ['nama' => 'Flamboyan',     'keterangan_wilayah' => 'RW 28'],
            ['nama' => 'Melati',        'keterangan_wilayah' => 'Depok'],
            ['nama' => 'Mawar',         'keterangan_wilayah' => 'Kalimanjung'],
            ['nama' => 'Sri Widadi 1',  'keterangan_wilayah' => 'RW 34'],
            ['nama' => 'Sri Widadi 2',  'keterangan_wilayah' => 'RW 35'],
            ['nama' => 'Arum Sari',     'keterangan_wilayah' => 'RW 36'],
            ['nama' => 'Mekar Sari',    'keterangan_wilayah' => 'RW 37'],
        ],
    ],
    [
        'nama' => 'Balecatur',
        'mode_posyandu' => 'terikat_dusun',
        'pasangan' => [
            ['dusun' => 'Pasekan Lor',             'posyandu' => 'Arum Melati'],
            ['dusun' => 'Jitengan',                'posyandu' => 'Bakti Siwi'],
            ['dusun' => 'Perum GCA',               'posyandu' => 'Citra Asri'],
            ['dusun' => 'Perum GGI',               'posyandu' => 'Gajah Maju'],
            ['dusun' => 'Perum Cipta Jati Permai', 'posyandu' => 'Harapan Bangsa'],
            ['dusun' => 'Gamol',                   'posyandu' => 'Intan'],
            ['dusun' => 'Perum Jatimas',           'posyandu' => 'Jatihusada'],
            ['dusun' => 'Perum Jatisawit Barat',   'posyandu' => 'Jatisawit Barat'],
            ['dusun' => 'Nyamplung Kidul',         'posyandu' => 'Mardi Siwi'],
            ['dusun' => 'Jatisawit',               'posyandu' => 'Mawar'],
            ['dusun' => 'Temuwuh Kidul',           'posyandu' => 'Mawar'],
            ['dusun' => 'Pasekan Kidul',           'posyandu' => 'Mekarsari'],
            ['dusun' => 'Ngaran',                  'posyandu' => 'Melati'],
            ['dusun' => 'Perum Jatisawit Timur',   'posyandu' => 'Melati Asri'],
            ['dusun' => 'Gejawan Kulon',           'posyandu' => 'Menur'],
            ['dusun' => 'Pereng Dawe',             'posyandu' => 'Nusa Indah'],
            ['dusun' => 'Gejawan Wetan',           'posyandu' => 'Parmadi Siwi'],
            ['dusun' => 'Perum PBA',               'posyandu' => 'PBA'],
            ['dusun' => 'Kluwih',                  'posyandu' => 'Rukun Mekar'],
            ['dusun' => 'Sumber Gamol',            'posyandu' => 'Saraswati'],
            ['dusun' => 'Temuwuh Lor',             'posyandu' => 'Suka Maju'],
            ['dusun' => 'Pereng Kembang',          'posyandu' => 'Suka Menanti'],
            ['dusun' => 'Perum Bale Asri',         'posyandu' => 'Tunas Asri'],
            ['dusun' => 'Sumber',                  'posyandu' => 'Tunas Delima'],
            ['dusun' => 'Sembung',                 'posyandu' => 'Tunas Harapan'],
            ['dusun' => 'Nyamplung Lor',           'posyandu' => 'Wijaya Kusuma'],
        ],
    ],
];
