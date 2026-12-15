<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;

class Vaksin extends Model
{
    protected $fillable = [
        'nama',
        'jenis',
        'usia_ideal_bulan',
        'usia_maks_bulan',
        'keterangan',
    ];

    protected $casts = [
        'usia_ideal_bulan' => 'integer',
        'usia_maks_bulan' => 'integer',
    ];

    public function imunisasi(): HasMany
    {
        return $this->hasMany(Imunisasi::class);
    }
}
