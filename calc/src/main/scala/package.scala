package eoi

import pureconfig.generic.auto.*
import cats.syntax.either.*
import spire.implicits.*
import com.typesafe.config.ConfigValueFactory
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import pureconfig.*
import pureconfig.configurable.*
import pureconfig.error.*
import spire.algebra.Order
import spire.math.Interval
import spire.math.interval.*
import scala.util.control.NonFatal

package object calc {

  given bigDecimalReader: ConfigReader[BigDecimal] = {

    val ct = summon[reflect.ClassTag[BigDecimal]]
    def underlying(string: String) = try Right(BigDecimal(string)) catch {
      case NonFatal(ex) => Left(CannotConvert(string, ct.toString, ex.toString))
    }

    ConfigReader[String].emap{
      case string if string.endsWith("%") => underlying(string.init).map(_ / 100)
      case other  => underlying(other)
    }

  }

  given localDateConvert: ConfigReader[LocalDate] = localDateConfigConvert(DateTimeFormatter.ISO_DATE)
  def anyMapReader[K,V](implicit kr: pureconfig.ConfigReader[K], vr: pureconfig.ConfigReader[V], ct: reflect.ClassTag[K]): ConfigReader[Map[K, V]] =
    genericMapReader[K,V](k => failuresToReason(kr.from(ConfigValueFactory.fromAnyRef(k, "")), ct))

  given failuresToReason[A](using in: Either[ConfigReaderFailures, A], ct: reflect.ClassTag[A]): Either[FailureReason, A] =
    in.leftMap(e => CannotConvert("", ct.toString, e.toString()))

  given charBdReader[A](using vr: ConfigReader[A]): ConfigReader[Map[Char, A]] =
      ConfigReader[Map[String, A]].map(_.flatMap{case (k,v) =>
        k.toList.map{x => (x, v)}
      })

  given taxPeriodReader: ConfigReader[Interval[LocalDate]] = {
    summon[ConfigReader[Int]].map(yearToPeriod).orElse(intervalReader[LocalDate])
  }

  given intervalReader[A](using i: ConfigReader[A], order: Order[A]): ConfigReader[Interval[A]] = {

    def read(boundType: Option[Char], value: String, closed: Char, open: Char, name: String): Either[FailureReason,Bound[A]] = {

      def inner(f: A => Bound[A]) = value match {
        case "inf" | "_" | "∞" => Right(Unbound[A]())
        case _ => i.from(ConfigValueFactory.fromAnyRef(value, name)).map(f).leftMap(e => CannotConvert(value, name, e.toString()))
      }

      boundType match {
        case Some(`closed`) => inner(Closed(_))
        case Some(`open`) => inner(Open(_))
        case e => Left(CannotConvert(e.toString, name, s"Invalid $name"))
      }
    }

    ConfigReader[String].map(_.split(",").toList).emap{
      case (l::u::Nil) => for {
        lower <- read(l.headOption, l.drop(1), '[', '(', "lower bound")
        upper <- read(u.lastOption, u.dropRight(1), ']', ')', "upper bound")        
      } yield Interval.fromBounds(lower,upper)
      case e => Left(CannotConvert(e.toString, "Interval", "Invalid Interval"))
    }
  }

  given periodMapReader = anyMapReader[Interval[LocalDate], Map[String, RateDefinition]]
  given classTwoReader = anyMapReader[Interval[LocalDate], ClassTwo]
  given catReader = anyMapReader[Char, String]

  given dateBDReader = anyMapReader[Interval[LocalDate], BigDecimal]
  given classThreeReader = anyMapReader[Interval[LocalDate], ClassThree]  

  given classFourReader = anyMapReader[Interval[LocalDate], ClassFour]    

  lazy val get = ConfigSource.default.load[Map[Interval[LocalDate], Map[String, RateDefinition]]] match {
    case Right(conf) => conf
    case Left(err) => throw new IllegalArgumentException(err.prettyPrint())
  }

  lazy val getP = ConfigSource.default.load[Configuration] match {
    case Right(conf) => conf
    case Left(err) => throw new IllegalArgumentException(err.prettyPrint())
  }

  def default(): Configuration = ConfigSource.default
    .load[Configuration] match {
      case Left(err) =>
        throw new IllegalStateException(s"Unable to read configuration: $err")
      case Right(c) => c
  }

  def fromFile(file: java.io.File): Configuration = 
      ConfigSource.file(file).load[Configuration] match {
      case Left(err) =>
        throw new IllegalStateException(s"Unable to read configuration: $err")
      case Right(c) => c
  }


}
