package dev.safekrakow.locator.spatial;

import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.msip.Point2D;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class DistrictPolygonLocator {

  private static final double BOUNDARY_EPSILON = 1e-6;

  public Optional<DistrictBoundary> findDistrict(Point2D point, List<DistrictBoundary> districts) {
    if (point == null
        || districts == null
        || !Double.isFinite(point.x())
        || !Double.isFinite(point.y())) {
      return Optional.empty();
    }

    for (DistrictBoundary district : districts) {
      if (district != null && contains(district, point)) {
        return Optional.of(district);
      }
    }
    return Optional.empty();
  }

  private boolean contains(DistrictBoundary district, Point2D point) {
    List<List<Point2D>> rings = district.rings();
    if (rings == null || rings.isEmpty()) {
      return false;
    }

    boolean inside = false;
    for (List<Point2D> ring : rings) {
      if (ring == null || ring.size() < 3) {
        continue;
      }
      if (isOnRingBoundary(ring, point)) {
        return true;
      }
      if (rayIntersectsRingOddTimes(ring, point)) {
        inside = !inside;
      }
    }
    return inside;
  }

  private static boolean rayIntersectsRingOddTimes(List<Point2D> ring, Point2D point) {
    double px = point.x();
    double py = point.y();
    boolean inside = false;

    int count = ring.size();
    for (int i = 0, j = count - 1; i < count; j = i++) {
      Point2D pi = ring.get(i);
      Point2D pj = ring.get(j);
      double xi = pi.x();
      double yi = pi.y();
      double xj = pj.x();
      double yj = pj.y();

      boolean intersects =
          ((yi > py) != (yj > py)) && (px < (xj - xi) * (py - yi) / (yj - yi) + xi);
      if (intersects) {
        inside = !inside;
      }
    }
    return inside;
  }

  private static boolean isOnRingBoundary(List<Point2D> ring, Point2D point) {
    int count = ring.size();
    for (int i = 0, j = count - 1; i < count; j = i++) {
      if (isOnSegment(ring.get(j), ring.get(i), point)) {
        return true;
      }
    }
    return false;
  }

  private static boolean isOnSegment(Point2D a, Point2D b, Point2D p) {
    double cross = (p.y() - a.y()) * (b.x() - a.x()) - (p.x() - a.x()) * (b.y() - a.y());
    if (Math.abs(cross)
        > BOUNDARY_EPSILON * Math.hypot(b.x() - a.x(), b.y() - a.y()) + BOUNDARY_EPSILON) {
      return false;
    }
    double minX = Math.min(a.x(), b.x()) - BOUNDARY_EPSILON;
    double maxX = Math.max(a.x(), b.x()) + BOUNDARY_EPSILON;
    double minY = Math.min(a.y(), b.y()) - BOUNDARY_EPSILON;
    double maxY = Math.max(a.y(), b.y()) + BOUNDARY_EPSILON;
    return p.x() >= minX && p.x() <= maxX && p.y() >= minY && p.y() <= maxY;
  }
}
