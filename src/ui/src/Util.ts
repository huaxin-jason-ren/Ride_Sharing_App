/**
 * Formats a price in cents to a dollar string like "$XX.XX".
 */
export function formatCentsToDollars(amountInCents: number): string {
    if (!Number.isFinite(amountInCents)) {
        return '$0.00';
    }

    const dollars = amountInCents / 100;
    return `$${dollars.toFixed(2)}`;
}

/**
 * Formats a date string to a localized date and time string.
 */
export function formatDateTime(dateString: string): string {
    try {
        return new Date(dateString).toLocaleString();
    } catch (error) {
        return 'Invalid Date';
    }
}


