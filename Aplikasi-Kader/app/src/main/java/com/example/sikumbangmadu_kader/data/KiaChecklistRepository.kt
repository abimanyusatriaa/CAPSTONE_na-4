package com.example.sikumbangmadu_kader.data

data class KiaQuestion(
    val id: Int,
    val question: String,
    val category: String = "Umum"
)

data class KiaAgeGroup(
    val label: String,
    val minMonths: Int,
    val maxMonths: Int,
    val questions: List<KiaQuestion>
)

object KiaChecklistRepository {

    val ageGroups: List<KiaAgeGroup> = listOf(
        // 1. 3 - 5 Bulan
        KiaAgeGroup(
            label = "3 - 5 Bulan",
            minMonths = 3,
            maxMonths = 5,
            questions = listOf(
                KiaQuestion(1, "Bayi bisa mengangkat kepala mandiri hingga setinggi 45 derajat?", "Motorik"),
                KiaQuestion(2, "Bayi bisa menggerakkan kepala dari kiri/kanan ke tengah?", "Motorik"),
                KiaQuestion(3, "Bayi bisa melihat dan menatap wajah anda?", "Penglihatan"),
                KiaQuestion(4, "Bayi bisa mengoceh spontan atau bereaksi dengan mengoceh?", "Bahasa"),
                KiaQuestion(5, "Bayi suka tertawa keras?", "Sosial"),
                KiaQuestion(6, "Bayi bereaksi terkejut terhadap suara keras?", "Pendengaran"),
                KiaQuestion(7, "Bayi membalas tersenyum ketika diajak bicara/tersenyum?", "Sosial"),
                KiaQuestion(8, "Bayi mengenal ibu dengan penglihatan, penciuman, pendengaran, kontak?", "Sosial")
            )
        ),
        // 2. 6 - 8 Bulan
        KiaAgeGroup(
            label = "6 - 8 Bulan",
            minMonths = 6,
            maxMonths = 8,
            questions = listOf(
                KiaQuestion(9, "Bayi bisa berbalik dari telungkup ke telentang?", "Motorik"),
                KiaQuestion(10, "Bayi bisa mengangkat kepala secara mandiri hingga tegak 90˚?", "Motorik"),
                KiaQuestion(11, "Bayi bisa mempertahankan posisi kepala tetap tegak dan stabil?", "Motorik"),
                KiaQuestion(12, "Bayi bisa menggenggam mainan kecil atau mainan bertangkai?", "Motorik Halus"),
                KiaQuestion(13, "Bayi bisa meraih benda yang ada dalam jangkauannya?", "Motorik Halus"),
                KiaQuestion(14, "Bayi bisa mengamati tangannya sendiri?", "Kognitif"),
                KiaQuestion(15, "Bayi berusaha memperluas pandangan?", "Kognitif"),
                KiaQuestion(16, "Bayi mengarahkan matanya pada benda-benda kecil?", "Penglihatan"),
                KiaQuestion(17, "Bayi mengeluarkan suara gembira bernada tinggi atau memekik?", "Bahasa"),
                KiaQuestion(18, "Bayi tersenyum ketika melihat mainan/gambar yang menarik saat bermain sendiri?", "Sosial")
            )
        ),
        // 3. 9 - 11 Bulan
        KiaAgeGroup(
            label = "9 - 11 Bulan",
            minMonths = 9,
            maxMonths = 11,
            questions = listOf(
                KiaQuestion(19, "Bayi bisa duduk secara mandiri?", "Motorik"),
                KiaQuestion(20, "Bayi belajar berdiri, kedua kakinya menyangga sebagian berat badan?", "Motorik"),
                KiaQuestion(21, "Bayi bisa merangkak meraih mainan atau mendekati seseorang?", "Motorik"),
                KiaQuestion(22, "Bayi bisa memindahkan benda dari satu tangan ke tangan lainnya?", "Motorik Halus"),
                KiaQuestion(23, "Bayi bisa memungut 2 benda, kedua tangan pegang 2 benda pada saat bersamaan?", "Motorik Halus"),
                KiaQuestion(24, "Bayi bisa memungut benda sebesar kacang dengan cara meraup?", "Motorik Halus"),
                KiaQuestion(25, "Bayi bersuara tanpa arti (mamama, bababa, dadada, tatatata)?", "Bahasa"),
                KiaQuestion(26, "Bayi mengenal ibu dengan penglihatan, penciuman, pendengaran, kontak?", "Sosial"),
                KiaQuestion(27, "Bayi bermain tepuk tangan / cilukba?", "Sosial"),
                KiaQuestion(28, "Bayi bergembira dengan melempar benda?", "Sosial"),
                KiaQuestion(29, "Bayi makan kue sendiri?", "Kemandirian")
            )
        ),
        // 4. 12 - 17 Bulan
        KiaAgeGroup(
            label = "12 - 17 Bulan",
            minMonths = 12,
            maxMonths = 17,
            questions = listOf(
                KiaQuestion(30, "Bayi bisa mengangkat badannya ke posisi berdiri?", "Motorik"),
                KiaQuestion(31, "Bayi belajar berdiri selama 30 detik atau berpegangan di kursi?", "Motorik"),
                KiaQuestion(32, "Bayi dapat berjalan dengan dituntun?", "Motorik"),
                KiaQuestion(33, "Bayi mengulurkan lengan/badan untuk meraih mainan yang diinginkan?", "Motorik"),
                KiaQuestion(34, "Bayi bisa menggenggam erat pensil?", "Motorik Halus"),
                KiaQuestion(35, "Bayi memasukkan benda ke mulut?", "Kognitif"),
                KiaQuestion(36, "Bayi mengulang menirukan bunyi yang didengar?", "Bahasa"),
                KiaQuestion(37, "Bayi menyebut 2-3 suku kata yang sama tanpa arti?", "Bahasa"),
                KiaQuestion(38, "Bayi mengeksplorasi sekitar, ingin tahu, ingin menyentuh apa saja?", "Kognitif"),
                KiaQuestion(39, "Bayi bereaksi terhadap suara yang perlahan atau bisikan?", "Pendengaran"),
                KiaQuestion(40, "Bayi senang diajak bermain \"CILUKBA\"?", "Sosial"),
                KiaQuestion(41, "Bayi mengenal anggota keluarga, takut pada orang yang belum dikenal?", "Sosial")
            )
        ),
        // 5. 18 - 23 Bulan
        KiaAgeGroup(
            label = "18 - 23 Bulan",
            minMonths = 18,
            maxMonths = 23,
            questions = listOf(
                KiaQuestion(42, "Anak bisa berdiri sendiri tanpa berpegangan?", "Motorik"),
                KiaQuestion(43, "Anak bisa membungkuk memungut mainan kemudian berdiri kembali?", "Motorik"),
                KiaQuestion(44, "Anak bisa berjalan mundur lima langkah?", "Motorik"),
                KiaQuestion(45, "Anak bisa memanggil ayah dengan kata \"papa\", memanggil ibu dengan kata \"mama\"?", "Bahasa"),
                KiaQuestion(46, "Anak bisa menumpuk dua kubus?", "Motorik Halus"),
                KiaQuestion(47, "Anak bisa memasukkan kubus di kotak?", "Motorik Halus"),
                KiaQuestion(48, "Anak bisa menunjuk apa yang diinginkan tanpa menangis/merengek?", "Sosial"),
                KiaQuestion(49, "Anak bisa memperlihatkan rasa cemburu / bersaing?", "Sosial")
            )
        ),
        // 6. 2 Tahun (24 - 35 Bulan)
        KiaAgeGroup(
            label = "2 Tahun",
            minMonths = 24,
            maxMonths = 35,
            questions = listOf(
                KiaQuestion(50, "Anak bisa berdiri sendiri tanpa berpegangan 30 detik?", "Motorik"),
                KiaQuestion(51, "Anak bisa berjalan tanpa terhuyung-huyung?", "Motorik"),
                KiaQuestion(52, "Anak bisa menumpuk 4 buah kubus?", "Motorik Halus"),
                KiaQuestion(53, "Anak bisa memungut benda kecil dengan ibu jari dan jari telunjuk?", "Motorik Halus"),
                KiaQuestion(54, "Anak bisa menggelindingkan bola ke arah sasaran?", "Motorik"),
                KiaQuestion(55, "Anak bisa menyebut 3 – 6 kata yang mempunyai arti?", "Bahasa"),
                KiaQuestion(56, "Anak bisa membantu/menirukan pekerjaan rumah tangga?", "Sosial"),
                KiaQuestion(57, "Anak bisa memegang cangkir sendiri, belajar makan-minum sendiri?", "Kemandirian")
            )
        ),
        // 7. 3 Tahun (36 - 47 Bulan)
        KiaAgeGroup(
            label = "3 Tahun",
            minMonths = 36,
            maxMonths = 47,
            questions = listOf(
                KiaQuestion(58, "Anak bisa jalan naik tangga sendiri?", "Motorik"),
                KiaQuestion(59, "Anak bisa bermain dan menendang bola kecil?", "Motorik"),
                KiaQuestion(60, "Anak bisa mencoret-coret pensil pada kertas?", "Motorik Halus"),
                KiaQuestion(61, "Anak bisa bicara dengan baik, menggunakan 2 kata?", "Bahasa"),
                KiaQuestion(62, "Anak bisa menunjuk 1 atau lebih bagian tubuhnya ketika diminta?", "Kognitif"),
                KiaQuestion(63, "Anak bisa melihat gambar dan dapat menyebut dengan benar nama 2 benda atau lebih?", "Kognitif"),
                KiaQuestion(64, "Anak bisa membantu memungut mainannya sendiri atau membantu mengangkat piring jika diminta?", "Sosial"),
                KiaQuestion(65, "Anak bisa makan nasi sendiri tanpa banyak tumpah?", "Kemandirian"),
                KiaQuestion(66, "Anak bisa melepas pakaiannya sendiri?", "Kemandirian")
            )
        ),
        // 8. 4 Tahun (48 - 59 Bulan)
        KiaAgeGroup(
            label = "4 Tahun",
            minMonths = 48,
            maxMonths = 59,
            questions = listOf(
                KiaQuestion(67, "Anak bisa berdiri 1 kaki 2 detik?", "Motorik"),
                KiaQuestion(68, "Anak bisa melompat kedua kaki diangkat?", "Motorik"),
                KiaQuestion(69, "Anak bisa mengayuh sepeda roda tiga?", "Motorik"),
                KiaQuestion(70, "Anak bisa menggambar garis lurus?", "Motorik Halus"),
                KiaQuestion(71, "Anak bisa menumpuk 8 buah kubus?", "Motorik Halus"),
                KiaQuestion(72, "Anak bisa mengenal 2-4 warna?", "Kognitif"),
                KiaQuestion(73, "Anak bisa menyebut nama, umur, tempat?", "Kognitif / Bahasa"),
                KiaQuestion(74, "Anak bisa mengerti arti kata di atas, di bawah, di depan?", "Kognitif"),
                KiaQuestion(75, "Anak bisa mendengarkan cerita?", "Bahasa"),
                KiaQuestion(76, "Anak bisa mencuci dan mengeringkan tangan sendiri?", "Kemandirian"),
                KiaQuestion(77, "Anak bermain bersama teman, mengikuti aturan permainan?", "Sosial"),
                KiaQuestion(78, "Anak bisa mengenakan sepatu sendiri?", "Kemandirian"),
                KiaQuestion(79, "Anak bisa mengenakan celana panjang, kemeja, baju?", "Kemandirian")
            )
        ),
        // 9. 5 Tahun (60 - 71 Bulan)
        KiaAgeGroup(
            label = "5 Tahun",
            minMonths = 60,
            maxMonths = 71,
            questions = listOf(
                KiaQuestion(80, "Anak bisa berdiri 1 kaki 6 detik?", "Motorik"),
                KiaQuestion(81, "Anak bisa melompat-lompat 1 kaki?", "Motorik"),
                KiaQuestion(82, "Anak bisa menari?", "Motorik"),
                KiaQuestion(83, "Anak bisa menggambar tanda silang?", "Motorik Halus"),
                KiaQuestion(84, "Anak bisa menggambar lingkaran?", "Motorik Halus"),
                KiaQuestion(85, "Anak bisa menggambar orang dengan 3 bagian tubuh?", "Motorik Halus"),
                KiaQuestion(86, "Anak bisa mengancing baju atau pakaian boneka?", "Motorik Halus"),
                KiaQuestion(87, "Anak bisa menyebut nama lengkap tanpa dibantu?", "Bahasa"),
                KiaQuestion(88, "Anak senang menyebut kata-kata baru?", "Bahasa"),
                KiaQuestion(89, "Anak senang bertanya tentang sesuatu?", "Kognitif"),
                KiaQuestion(90, "Anak bisa menjawab pertanyaan dengan kata-kata yang benar?", "Bahasa"),
                KiaQuestion(91, "Anak bisa bicara yang mudah dimengerti?", "Bahasa"),
                KiaQuestion(92, "Anak bisa membandingkan/membedakan sesuatu dari ukuran dan bentuknya?", "Kognitif"),
                KiaQuestion(93, "Anak bisa menyebut angka, menghitung jari?", "Kognitif"),
                KiaQuestion(94, "Anak bisa menyebut nama-nama hari?", "Kognitif"),
                KiaQuestion(95, "Anak bisa berpakaian sendiri tanpa dibantu?", "Kemandirian"),
                KiaQuestion(96, "Anak bisa menggosok gigi tanpa dibantu?", "Kemandirian"),
                KiaQuestion(97, "Anak bereaksi tenang dan tidak rewel ketika ditinggal ibu?", "Sosial")
            )
        ),
        // 10. 6 Tahun (>= 72 Bulan)
        KiaAgeGroup(
            label = "6 Tahun",
            minMonths = 72,
            maxMonths = 120,
            questions = listOf(
                KiaQuestion(98, "Anak bisa berjalan lurus?", "Motorik"),
                KiaQuestion(99, "Anak bisa berdiri dengan 1 kaki selama 11 detik?", "Motorik"),
                KiaQuestion(100, "Anak bisa menggambar orang lengkap dengan 6 bagian?", "Motorik Halus"),
                KiaQuestion(101, "Anak bisa menangkap bola kecil dengan kedua tangan?", "Motorik"),
                KiaQuestion(102, "Anak bisa menggambar segi empat?", "Motorik Halus"),
                KiaQuestion(103, "Anak bisa mengerti arti lawan kata?", "Kognitif"),
                KiaQuestion(104, "Anak bisa mengerti pembicaraan yang menggunakan 7 kata atau lebih?", "Bahasa"),
                KiaQuestion(105, "Anak bisa menjawab pertanyaan tentang benda terbuat dari apa dan kegunaannya?", "Kognitif"),
                KiaQuestion(106, "Anak bisa mengenal angka, bisa menghitung angka 5 - 10?", "Kognitif"),
                KiaQuestion(107, "Anak bisa mengenal warna-warni?", "Kognitif"),
                KiaQuestion(108, "Anak bisa mengungkapkan simpati?", "Sosial"),
                KiaQuestion(109, "Anak bisa mengikuti aturan permainan?", "Sosial"),
                KiaQuestion(110, "Anak bisa berpakaian sendiri tanpa dibantu?", "Kemandirian")
            )
        )
    )

    fun parseAgeToMonths(ageString: String?): Int {
        if (ageString.isNullOrBlank()) return 6
        val clean = ageString.lowercase()
        var months = 0
        if (clean.contains("thn") || clean.contains("tahun")) {
            val parts = clean.split("thn", "tahun")
            val yearNum = parts[0].filter { it.isDigit() }.toIntOrNull() ?: 0
            months += yearNum * 12
            if (parts.size > 1) {
                val monthNum = parts[1].filter { it.isDigit() }.toIntOrNull() ?: 0
                months += monthNum
            }
        } else {
            months = clean.filter { it.isDigit() }.toIntOrNull() ?: 6
        }
        return months
    }

    fun getQuestionsForAge(ageString: String?): KiaAgeGroup {
        val months = parseAgeToMonths(ageString)
        return ageGroups.find { months in it.minMonths..it.maxMonths }
            ?: (if (months < 3) ageGroups.first() else ageGroups.last())
    }
}
