<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;

class Kalurahan extends Model
{
    protected $fillable = [
        'nama',
        'mode_posyandu',
    ];

    public function dusuns(): HasMany
    {
        return $this->hasMany(Dusun::class);
    }

    public function posyandus(): HasMany
    {
        return $this->hasMany(Posyandu::class);
    }
}
