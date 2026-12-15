<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\BelongsToMany;
use Illuminate\Database\Eloquent\Relations\HasMany;

class Dusun extends Model
{
    protected $fillable = [
        'kalurahan_id',
        'nama',
    ];

    public function kalurahan(): BelongsTo
    {
        return $this->belongsTo(Kalurahan::class);
    }

    public function posyandus(): BelongsToMany
    {
        return $this->belongsToMany(Posyandu::class, 'dusun_posyandu')
            ->withTimestamps();
    }

    public function anaks(): HasMany
    {
        return $this->hasMany(Anak::class);
    }
}
