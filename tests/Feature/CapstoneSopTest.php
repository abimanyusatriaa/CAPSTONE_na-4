<?php

namespace Tests\Feature;

use App\Models\Anak;
use App\Models\Posyandu;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\RateLimiter;
use Illuminate\Support\Facades\Storage;
use Tests\TestCase;

class CapstoneSopTest extends TestCase
{
    use RefreshDatabase;

    private Posyandu $posyandu1;
    private Posyandu $posyandu2;
    private User $bidan;
    private User $kaderA;
    private User $kaderB;
    private User $kaderPos2;

    protected function setUp(): void
    {
        parent::setUp();

        $this->posyandu1 = Posyandu::create([
            'nama_posyandu' => 'Posyandu Melati Test',
            'alamat' => 'Dusun Gamping Lor',
            'dusun' => 'Gamping Lor',
            'kelurahan' => 'Ambarketawang',
            'kecamatan' => 'Gamping',
        ]);

        $this->posyandu2 = Posyandu::create([
            'nama_posyandu' => 'Posyandu Cempaka Test',
            'alamat' => 'Dusun Kwarasan',
            'dusun' => 'Kwarasan',
            'kelurahan' => 'Balecatur',
            'kecamatan' => 'Gamping',
        ]);

        $this->bidan = User::create([
            'name' => 'Bidan Ratih Test',
            'email' => 'bidan.test@posyandu.local',
            'password' => Hash::make('Secret123!'),
            'role' => 'bidan',
            'status_aktif' => 'aktif',
        ]);

        $this->kaderA = User::create([
            'name' => 'Kader A Test',
            'email' => 'kader.a@posyandu.local',
            'password' => Hash::make('Secret123!'),
            'role' => 'kader',
            'posyandu_id' => $this->posyandu1->id,
            'status_aktif' => 'aktif',
        ]);

        $this->kaderB = User::create([
            'name' => 'Kader B Test',
            'email' => 'kader.b@posyandu.local',
            'password' => Hash::make('Secret123!'),
            'role' => 'kader',
            'posyandu_id' => $this->posyandu1->id,
            'status_aktif' => 'aktif',
        ]);

        $this->kaderPos2 = User::create([
            'name' => 'Kader Pos 2 Test',
            'email' => 'kader.pos2@posyandu.local',
            'password' => Hash::make('Secret123!'),
            'role' => 'kader',
            'posyandu_id' => $this->posyandu2->id,
            'status_aktif' => 'aktif',
        ]);
    }

    private function resetAuth(): void
    {
        $this->app['auth']->forgetGuards();
    }

    public function test_login_valid_and_invalid_credentials(): void
    {
        $res = $this->postJson('/api/login', [
            'email' => 'bidan.test@posyandu.local',
            'password' => 'Secret123!',
        ]);

        $res->assertStatus(200)
            ->assertJsonPath('success', true)
            ->assertJsonStructure(['data' => ['user', 'token']]);

        $bad = $this->postJson('/api/login', [
            'email' => 'bidan.test@posyandu.local',
            'password' => 'WrongPassword',
        ]);

        $bad->assertStatus(422);
    }

    public function test_inactive_user_cannot_login(): void
    {
        User::create([
            'name' => 'Kader Nonaktif',
            'email' => 'nonaktif@posyandu.local',
            'password' => Hash::make('Secret123!'),
            'role' => 'kader',
            'posyandu_id' => $this->posyandu1->id,
            'status_aktif' => 'tidak_aktif',
        ]);

        $this->postJson('/api/login', [
            'email' => 'nonaktif@posyandu.local',
            'password' => 'Secret123!',
        ])->assertStatus(403);
    }

    public function test_login_brute_force_rate_limiter_blocks_after_5_attempts(): void
    {
        $email = 'bruteforce@posyandu.local';
        RateLimiter::clear($email . '|127.0.0.1');

        for ($i = 0; $i < 5; $i++) {
            $this->postJson('/api/login', [
                'email' => $email,
                'password' => 'wrong-pass',
            ])->assertStatus(422);
        }

        // Percobaan ke-6 dalam 1 menit wajib diblokir (HTTP 429)
        $this->postJson('/api/login', [
            'email' => $email,
            'password' => 'wrong-pass',
        ])->assertStatus(429);
    }

    public function test_oversized_json_payload_is_rejected_with_413(): void
    {
        $token = $this->bidan->createToken('test')->plainTextToken;

        // Payload > 10 KB (15 KB) harus ditolak dengan HTTP 413 Payload Too Large
        $largeString = str_repeat('A', 15000);
        $this->withToken($token)
            ->postJson('/api/anak', [
                'posyandu_id' => $this->posyandu1->id,
                'nama' => $largeString,
                'jenis_kelamin' => 'Laki-laki',
                'tanggal_lahir' => '2025-01-01',
                'nama_orang_tua' => 'Orang Tua',
                'kelurahan' => 'Ambarketawang',
                'dusun' => 'Gamping Lor',
            ])
            ->assertStatus(413);
    }

    public function test_input_sanitization_strips_xss_tags(): void
    {
        $token = $this->kaderA->createToken('test')->plainTextToken;

        $res = $this->withToken($token)->postJson('/api/anak', [
            'nama' => '<script>alert(1)</script>Budi Santoso',
            'jenis_kelamin' => 'Laki-laki',
            'tanggal_lahir' => '2025-02-15',
            'nama_orang_tua' => '<b>Siti</b> Aminah',
            'no_telepon_orang_tua' => '081234567890',
            'kelurahan' => 'Ambarketawang',
            'dusun' => 'Gamping Lor',
            'rt' => '01',
            'rw' => '02',
        ]);

        $res->assertStatus(201);
        $this->assertEquals('alert(1)Budi Santoso', $res->json('data.nama'));
        $this->assertEquals('Siti Aminah', $res->json('data.nama_orang_tua'));
    }

    public function test_crud_anak_pagination_and_role_access_validation(): void
    {
        $kaderToken = $this->kaderA->createToken('test')->plainTextToken;
        $kader2Token = $this->kaderPos2->createToken('test')->plainTextToken;
        $bidanToken = $this->bidan->createToken('test')->plainTextToken;

        // 1. Create (Kader)
        $create = $this->withToken($kaderToken)->postJson('/api/anak', [
            'nama' => 'Viviana Putri',
            'jenis_kelamin' => 'Perempuan',
            'tanggal_lahir' => '2025-05-10',
            'nama_orang_tua' => 'Ibu Viviana',
            'no_telepon_orang_tua' => '08123456789',
            'kelurahan' => 'Ambarketawang',
            'dusun' => 'Gamping Lor',
            'rt' => '01',
            'rw' => '02',
        ]);
        $create->assertStatus(201);
        $anakId = $create->json('data.id');

        // 2. Read dengan Pagination (SOP Section 5)
        $list = $this->withToken($kaderToken)->getJson('/api/anak?per_page=10&page=1');
        $list->assertStatus(200)
            ->assertJsonPath('pagination.per_page', 10)
            ->assertJsonPath('pagination.total', 1);

        // 3. Validasi Akses: Kader Posyandu lain tidak boleh lihat anak Posyandu 1
        $this->resetAuth();
        $this->withToken($kader2Token)->getJson("/api/anak/{$anakId}")
            ->assertStatus(403);

        // 4. Validasi Akses: Kader tidak boleh edit/hapus data anak
        $this->resetAuth();
        $this->withToken($kaderToken)->deleteJson("/api/anak/{$anakId}")
            ->assertStatus(403);

        // 5. Update (Bidan)
        $this->resetAuth();
        $this->withToken($bidanToken)->putJson("/api/anak/{$anakId}", [
            'posyandu_id' => $this->posyandu1->id,
            'nama' => 'Viviana Putri Updated',
            'jenis_kelamin' => 'Perempuan',
            'tanggal_lahir' => '2025-05-10',
            'nama_orang_tua' => 'Ibu Viviana',
            'no_telepon_orang_tua' => '08123456789',
            'kelurahan' => 'Ambarketawang',
            'dusun' => 'Gamping Lor',
            'rt' => '01',
            'rw' => '02',
        ])->assertStatus(200)
            ->assertJsonPath('data.nama', 'Viviana Putri Updated');

        // 6. Delete (Bidan)
        $this->withToken($bidanToken)->deleteJson("/api/anak/{$anakId}")
            ->assertStatus(200);
        $this->assertSoftDeleted('anaks', ['id' => $anakId]);
    }

    public function test_kunjungan_isolation_per_kader_and_role_guard(): void
    {
        $bidanToken = $this->bidan->createToken('test')->plainTextToken;
        $kaderAToken = $this->kaderA->createToken('test')->plainTextToken;
        $kaderBToken = $this->kaderB->createToken('test')->plainTextToken;

        // Kader dilarang membuat jadwal kunjungan
        $this->withToken($kaderAToken)->postJson('/api/kunjungan', [
            'posyandu_id' => $this->posyandu1->id,
            'kader_id' => $this->kaderA->id,
            'lokasi' => $this->posyandu1->nama_posyandu,
            'tanggal_kunjungan' => now()->addDays(2)->toDateString(),
        ])->assertStatus(403);

        // Bidan membuat jadwal khusus untuk Kader A
        $this->resetAuth();
        $this->withToken($bidanToken)->postJson('/api/kunjungan', [
            'posyandu_id' => $this->posyandu1->id,
            'kader_id' => $this->kaderA->id,
            'lokasi' => $this->posyandu1->nama_posyandu,
            'tanggal_kunjungan' => now()->addDays(2)->toDateString(),
            'waktu_mulai' => '08:00',
            'waktu_selesai' => '11:00',
            'keterangan' => 'Posyandu Rutin',
        ])->assertStatus(201);

        // Kader A melihat 1 jadwal + pagination, Kader B (Posyandu sama) melihat 0 jadwal
        $this->resetAuth();
        $this->withToken($kaderAToken)->getJson('/api/kunjungan')
            ->assertStatus(200)
            ->assertJsonCount(1, 'data')
            ->assertJsonStructure(['pagination' => ['current_page', 'per_page', 'total', 'last_page']]);

        $this->resetAuth();
        $this->withToken($kaderBToken)->getJson('/api/kunjungan')
            ->assertStatus(200)
            ->assertJsonCount(0, 'data');
    }

    public function test_file_upload_extension_restriction_and_secure_controller_access(): void
    {
        Storage::fake('local');
        $kaderToken = $this->kaderA->createToken('test')->plainTextToken;
        $kader2Token = $this->kaderPos2->createToken('test')->plainTextToken;
        $bidanToken = $this->bidan->createToken('test')->plainTextToken;

        // 1. Tolak ekstensi berbahaya (.php)
        $badFile = UploadedFile::fake()->create('exploit.php', 10, 'application/x-httpd-php');
        $this->withToken($kaderToken)->post('/api/anak', [
            'nama' => 'Test File Buruk',
            'jenis_kelamin' => 'Laki-laki',
            'tanggal_lahir' => '2025-03-01',
            'nama_orang_tua' => 'Ortu',
            'kelurahan' => 'Ambarketawang',
            'dusun' => 'Gamping Lor',
            'foto' => $badFile,
        ], ['Accept' => 'application/json'])->assertStatus(422);

        // 2. Terima gambar valid (PNG) & simpan di private disk 'local'
        $validImg = UploadedFile::fake()->create('anak.png', 100, 'image/png');
        $ok = $this->withToken($kaderToken)->post('/api/anak', [
            'nama' => 'Test File Valid',
            'jenis_kelamin' => 'Perempuan',
            'tanggal_lahir' => '2025-03-01',
            'nama_orang_tua' => 'Ortu',
            'kelurahan' => 'Ambarketawang',
            'dusun' => 'Gamping Lor',
            'foto' => $validImg,
        ], ['Accept' => 'application/json']);

        $ok->assertStatus(201);
        $fotoPath = $ok->json('data.foto');
        $this->assertNotEmpty($fotoPath);
        Storage::disk('local')->assertExists($fotoPath);

        // 3. Akses file wajib lewat controller terautentikasi & terotorisasi
        $filename = basename($fotoPath);
        $this->resetAuth();
        $this->withHeaders(['Authorization' => ''])->getJson("/api/files/anak/{$filename}")->assertStatus(401);
        $this->resetAuth();
        $this->withToken($kader2Token)->get("/api/files/anak/{$filename}")->assertStatus(403);
        $this->resetAuth();
        $this->withToken($kaderToken)->get("/api/files/anak/{$filename}")->assertStatus(200);
        $this->resetAuth();
        $this->withToken($bidanToken)->get("/api/files/anak/{$filename}")->assertStatus(200);
    }
}
