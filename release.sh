#!/bin/bash
# Linsoft Browser - Automated Release Script
# Usage: ./release.sh [version]

set -e

VERSION="${1:-2.0.32}"
INSTALLER="dist/Linsoft-Browser-Setup-${VERSION}.exe"
REPO="Linsoft1/v2.0.1"

echo "🚀 Releasing Linsoft Browser v${VERSION}"
echo "=================================="

# Check if installer exists
if [ ! -f "$INSTALLER" ]; then
    echo "❌ Error: Installer not found: $INSTALLER"
    exit 1
fi

# Check if gh CLI is installed
if ! command -v gh &> /dev/null; then
    echo "❌ GitHub CLI not installed. Install from: https://cli.github.com/"
    exit 1
fi

# Check authentication
if ! gh auth status &> /dev/null; then
    echo "❌ Not authenticated with GitHub. Run: gh auth login"
    exit 1
fi

echo "✅ Installer found: $(ls -lh $INSTALLER | awk '{print $5}')"
echo "✅ GitHub CLI authenticated"

# Create release
echo ""
echo "📝 Creating GitHub release..."

gh release create "v${VERSION}" "$INSTALLER" \
  --repo "$REPO" \
  --title "Linsoft Browser ${VERSION} - Security & Performance Release" \
  --notes-file RELEASE_NOTES_v${VERSION}.md \
  --target main

echo ""
echo "✅ Release created successfully!"
echo ""
echo "📍 Release URL:"
echo "   https://github.com/$REPO/releases/tag/v${VERSION}"
echo ""
echo "📝 Next steps:"
echo "   1. Update website with download link"
echo "   2. Copy content from WEBSITE_UPDATE_v${VERSION}.md"
echo "   3. Share on social media"
echo ""
echo "🎉 Done!"
