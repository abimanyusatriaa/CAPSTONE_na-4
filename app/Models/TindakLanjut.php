<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class TindakLanjut extends Model
{
    protected $fillable = [
        'pemeriksaan_id',
        'bidan_id',
        'jenis_tindak_lanjut',
        'keterangan',
        'catatan_klinis',
        'tanggal_rencana',
        'status',
        'tanggal_selesai',
    ];

    protected $casts = [
        'tanggal_rencana' => 'date',
        'tanggal_selesai' => 'date',
    ];

    public function pemeriksaan(): BelongsTo
    {
        return $this->belongsTo(Pemeriksaan::class);
    }

    public function bidan(): BelongsTo
    {
        return $this->belongsTo(User::class, 'bidan_id');
    }
}