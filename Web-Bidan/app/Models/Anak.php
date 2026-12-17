<?php

namespace App\Models;

use Carbon\Carbon;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\SoftDeletes;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Database\Eloquent\Casts\Attribute;

class Anak extends Model
{
    use SoftDeletes;

    protected $fillable = [
        'posyandu_id',
        'dusun_id',
        'nama',
        'jenis_kelamin',
        'tanggal_lahir',
        'nama_orang_tua',
        'no_telepon_orang_tua',
        'kelurahan',
        'dusun',
        'rt',
        'rw',
        'foto',
    ];

    protected $casts = [
        'tanggal_lahir' => 'date',
    ];

    protected $appends = [
        'usia_bulan',
        'kategori_usia',
        'status_gizi_terakhir',
        'bb_terakhir',
        'tb_terakhir',
        'tanggal_ukur_terakhir',
    ];

    // ─── Relations ──────────────────────────────────────────────────

    public function posyandu(): BelongsTo
    {
        return $this->belongsTo(Posyandu::class);
    }

    public function dusunRef(): BelongsTo
    {
        return $this->belongsTo(Dusun::class, 'dusun_id');
    }

    public function pemeriksaan(): HasMany
    {
        return $this->hasMany(Pemeriksaan::class);
    }

    public function kunjungan(): HasMany
    {
        return $this->hasMany(Kunjungan::class);
    }

    public function imunisasi(): HasMany
    {
        return $this->hasMany(Imunisasi::class);
    }

    // ─── Accessors ──────────────────────────────────────────────────

    /**
     * Usia anak dalam bulan, dihitung dari tanggal_lahir.
     */
    protected function usiaBulan(): Attribute
    {
        return Attribute::get(function () {
            if (!$this->tanggal_lahir) {
                return null;
            }

            return (int) $this->tanggal_lahir->diffInMonths(Carbon::now());
        });
    }

    /**
     * Kategori usia berdasarkan usia dalam bulan:
     *   0–11   → 'bayi'
     *   12–59  → 'balita'
     *   60–200 → 'remaja'
     *   >200   → 'melewati_batas'
     */
    protected function kategoriUsia(): Attribute
    {
        return Attribute::get(function () {
            $bulan = $this->usia_bulan;

            if ($bulan === null) {
                return null;
            }

            return match (true) {
                $bulan <= 11  => 'bayi',
                $bulan <= 59  => 'balita',
                $bulan <= 200 => 'remaja',
                default       => 'melewati_batas',
            };
        });
    }

    /**
     * Helper untuk mengambil pemeriksaan terbaru (prioritas status_validasi = disetujui).
     */
    protected function getLatestPemeriksaanRecord()
    {
        if ($this->relationLoaded('pemeriksaan')) {
            return $this->pemeriksaan->where('status_validasi', 'disetujui')->first()
                ?? $this->pemeriksaan->first();
        }

        return $this->pemeriksaan()
            ->where('status_validasi', 'disetujui')
            ->orderByDesc('tanggal_pemeriksaan')
            ->first()
            ?? $this->pemeriksaan()->orderByDesc('tanggal_pemeriksaan')->first();
    }

    /**
     * Status gizi dari pemeriksaan terbaru: 'normal', 'kurang', 'buruk', atau null.
     */
    protected function statusGiziTerakhir(): Attribute
    {
        return Attribute::get(function () {
            $pem = $this->getLatestPemeriksaanRecord();

            return $pem?->status_gizi ?: ($pem ? 'normal' : null);
        });
    }

    /**
     * Berat badan dari pemeriksaan terbaru.
     */
    protected function bbTerakhir(): Attribute
    {
        return Attribute::get(function () {
            $pem = $this->getLatestPemeriksaanRecord();

            return $pem ? (float) $pem->berat_badan : null;
        });
    }

    /**
     * Tinggi badan dari pemeriksaan terbaru.
     */
    protected function tbTerakhir(): Attribute
    {
        return Attribute::get(function () {
            $pem = $this->getLatestPemeriksaanRecord();

            return $pem ? (float) $pem->tinggi_badan : null;
        });
    }

    /**
     * Tanggal pengukuran dari pemeriksaan terbaru.
     */
    protected function tanggalUkurTerakhir(): Attribute
    {
        return Attribute::get(function () {
            $pem = $this->getLatestPemeriksaanRecord();

            return $pem?->tanggal_pemeriksaan?->format('Y-m-d H:i:s');
        });
    }

    // ─── Scopes ─────────────────────────────────────────────────────

    /**
     * Scope: hanya anak yang masih dalam rentang usia pemantauan (≤ 200 bulan).
     */
    public function scopeDipantau(Builder $query): Builder
    {
        $batasLahir = Carbon::now()->subMonths(200);

        return $query->where('tanggal_lahir', '>=', $batasLahir);
    }
}