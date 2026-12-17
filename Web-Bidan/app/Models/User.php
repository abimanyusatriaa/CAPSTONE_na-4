<?php

namespace App\Models;

use Database\Factories\UserFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\Hidden;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Foundation\Auth\User as Authenticatable;
use Illuminate\Notifications\Notifiable;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Database\Eloquent\Builder;
use Laravel\Sanctum\HasApiTokens;

#[Fillable([
    'name',
    'email',
    'password',
    'role',
    'posyandu_id',
    'nik',
    'no_telepon',
    'alamat',
    'status_aktif',
    'wilayah_kerja',
    'tanggal_bergabung',
])]
#[Hidden([
    'password',
    'remember_token',
])]
class User extends Authenticatable
{
    /** @use HasFactory<UserFactory> */
    use HasApiTokens, HasFactory, Notifiable;

    public function posyandu(): BelongsTo
    {
        return $this->belongsTo(Posyandu::class);
    }

    public function pemeriksaan(): HasMany
    {
        return $this->hasMany(Pemeriksaan::class, 'kader_id');
    }

    public function validasi(): HasMany
    {
        return $this->hasMany(Validasi::class, 'bidan_id');
    }

    public function diagnosis(): HasMany
    {
        return $this->hasMany(Diagnosis::class, 'bidan_id');
    }

    public function tindakLanjut(): HasMany
    {
        return $this->hasMany(TindakLanjut::class, 'bidan_id');
    }

    public function kunjungan(): HasMany
    {
        return $this->hasMany(Kunjungan::class, 'kader_id');
    }

    public function kunjunganBidan(): HasMany
    {
        return $this->hasMany(Kunjungan::class, 'bidan_id');
    }

    public function imunisasi(): HasMany
    {
        return $this->hasMany(Imunisasi::class, 'kader_id');
    }

    // ─── Scopes & Helper Methods ────────────────────────────────────

    /**
     * Jumlah kunjungan yang ditangani user pada bulan berjalan.
     */
    public function jumlahKunjunganBulanIni(): int
    {
        return $this->kunjungan()
            ->whereYear('tanggal_kunjungan', now()->year)
            ->whereMonth('tanggal_kunjungan', now()->month)
            ->count();
    }

    /**
     * Jumlah anak unik yang pernah diperiksa oleh user ini
     * (distinct anak_id dari pemeriksaans).
     */
    public function jumlahAnakDitangani(): int
    {
        return $this->pemeriksaan()
            ->distinct('anak_id')
            ->count('anak_id');
    }

    /**
     * Scope: hanya user dengan status aktif.
     */
    public function scopeAktif(Builder $query): Builder
    {
        return $query->where('status_aktif', 'aktif');
    }

    protected function casts(): array
    {
        return [
            'email_verified_at' => 'datetime',
            'password' => 'hashed',
            'tanggal_bergabung' => 'date',
        ];
    }
}