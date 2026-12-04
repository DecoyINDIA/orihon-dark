"""Shared CLI options for selecting a single paper variant."""

DEFAULT_VARIANT = "dark"
VARIANTS = ("light", "dark")


def add_variant_argument(parser):
    parser.add_argument("--variant", choices=VARIANTS, default=DEFAULT_VARIANT,
                        help="paper variant to process (default: %(default)s)")
