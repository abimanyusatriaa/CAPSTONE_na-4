<?php

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

/**
 * Sanitasi & masking input berbahaya (XSS / HTML tag / null-byte injection)
 * di sisi backend untuk seluruh API request, tanpa mengubah field password.
 */
class SanitizeInput
{
    private const EXCLUDED_KEYS = [
        'password',
        'current_password',
        'password_confirmation',
        'new_password',
    ];

    public function handle(Request $request, Closure $next): Response
    {
        $input = $request->all();
        if (!empty($input)) {
            $sanitized = $this->sanitizeRecursive($input);
            $request->merge($sanitized);
        }

        return $next($request);
    }

    private function sanitizeRecursive(array $data): array
    {
        foreach ($data as $key => $value) {
            if (in_array((string) $key, self::EXCLUDED_KEYS, true)) {
                continue;
            }

            if (is_array($value)) {
                $data[$key] = $this->sanitizeRecursive($value);
            } elseif (is_string($value)) {
                // Hapus null-byte, script/tag HTML berbahaya, dan rapikan spasi ujung
                $clean = str_replace("\0", '', $value);
                $clean = strip_tags($clean);
                $data[$key] = trim($clean);
            }
        }

        return $data;
    }
}
