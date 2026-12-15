<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class Imunisasi extends Model
{
    protected $fillable = [
        'anak_id',
        'vaksin_id',
        'kader_id',
        'tanggal_pemberian',
        'status',
        'alasan',
    ];

    protected $casts = [
        'tanggal_pemberian' => 'date',
    ];

    public function anak(): BelongsTo
    {
        return $this->belongsTo(Anak::class);
    }

    public function vaksin(): BelongsTo
    {
        return $this->belongsTo(Vaksin::class);
    }

    public function kader(): BelongsTo
    {
        return $this->belongsTo(User::class, 'kader_id');
    }
}
