<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class HasilChecklist extends Model
{
    protected $fillable = [
        'pemeriksaan_id',
        'kategori',
        'pertanyaan',
        'hasil',
        'catatan',
    ];

    public function pemeriksaan()
    {
        return $this->belongsTo(Pemeriksaan::class);
    }
}