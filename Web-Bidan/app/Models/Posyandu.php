<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Casts\Attribute;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\BelongsToMany;
use Illuminate\Database\Eloquent\Relations\HasMany;

class Posyandu extends Model
{
    protected $fillable = [
        'kalurahan_id',
        'nama_posyandu',
        'keterangan_wilayah',
        'alamat',
        'no_telepon',
        'nama_pic',
        'dusun',
        'kelurahan',
        'kecamatan',
        'latitude',
        'longitude',
    ];

    protected $appends = [
        'nama_lengkap',
    ];

    public function kalurahan(): BelongsTo
    {
        return $this->belongsTo(Kalurahan::class);
    }

    public function dusuns(): BelongsToMany
    {
        return $this->belongsToMany(Dusun::class, 'dusun_posyandu')
            ->withTimestamps();
    }

    public function users(): HasMany
    {
        return $this->hasMany(User::class);
    }

    public function anak(): HasMany
    {
        return $this->hasMany(Anak::class);
    }

    public function kunjungan(): HasMany
    {
        return $this->hasMany(Kunjungan::class);
    }

    /**
     * Label unik posyandu: "{nama_posyandu} ({kalurahan})"
     * untuk tampilan di luar dropdown bergrup.
     */
    protected function namaLengkap(): Attribute
    {
        return Attribute::get(function () {
            $kalNama = $this->relationLoaded('kalurahan')
                ? $this->kalurahan?->nama
                : ($this->kalurahan_id ? $this->kalurahan()->value('nama') : null);

            $kel = $kalNama ?: $this->kelurahan;

            return $kel ? "{$this->nama_posyandu} ({$kel})" : $this->nama_posyandu;
        });
    }
}