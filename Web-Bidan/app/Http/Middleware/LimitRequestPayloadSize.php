<?php

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

/**
 * Middleware pembatas ukuran payload/request sesuai SOP Capstone:
 * - Request non-upload (JSON / query): maksimal 10 KB (configurable via .env)
 * - Request multipart upload file: maksimal 5 MB dan dibatasi jumlah file
 * - Payload besar (misal 10 MB) langsung ditolak dengan HTTP 413.
 */
class LimitRequestPayloadSize
{
    public function handle(Request $request, Closure $next): Response
    {
        $maxJsonBytes = (int) env('API_MAX_JSON_PAYLOAD_BYTES', 10240); // 10 KB default
        $maxUploadBytes = (int) env('API_MAX_UPLOAD_PAYLOAD_BYTES', 5242880); // 5 MB default
        $maxFiles = (int) env('API_MAX_UPLOAD_FILES', 2);

        $contentType = strtolower((string) $request->header('Content-Type', ''));
        $isMultipart = str_contains($contentType, 'multipart/form-data');

        // Hitung ukuran payload (baik dari Content-Length maupun panjang body aktual)
        $contentLength = (int) $request->header('Content-Length', 0);
        $rawContentLen = strlen((string) $request->getContent());
        $queryLen = strlen((string) $request->getQueryString());
        $payloadBytes = max($contentLength, $rawContentLen);

        if ($isMultipart) {
            if ($payloadBytes > $maxUploadBytes) {
                return response()->json([
                    'success' => false,
                    'message' => 'Ukuran file/payload melebihi batas maksimum yang diizinkan (' . round($maxUploadBytes / 1048576, 1) . ' MB).',
                ], 413);
            }

            $allFiles = $request->allFiles();
            $fileCount = 0;
            array_walk_recursive($allFiles, function () use (&$fileCount) {
                $fileCount++;
            });

            if ($fileCount > $maxFiles) {
                return response()->json([
                    'success' => false,
                    'message' => "Jumlah file melebihi batas maksimum ({$maxFiles} file per permintaan).",
                ], 422);
            }
        } else {
            if ($payloadBytes > $maxJsonBytes || $queryLen > $maxJsonBytes) {
                return response()->json([
                    'success' => false,
                    'message' => 'Ukuran payload/query melebihi batas aman maksimum (' . round($maxJsonBytes / 1024) . ' KB).',
                ], 413);
            }
        }

        return $next($request);
    }
}
