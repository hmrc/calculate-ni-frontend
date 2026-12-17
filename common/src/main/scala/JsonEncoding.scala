/*
 * Copyright 2024 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package eoi

import io.circe._, io.circe.generic.semiauto._, io.circe.parser._, io.circe.syntax._
import java.time.LocalDate
import spire.math.Interval
import spire.math.interval._
import cats.implicits._

object EoiJsonEncoding {

  // Todo enumeratum? Scala 3 enum backporting? 
  implicit def class1BandKeyEncoder: KeyEncoder[Class1Band] = new KeyEncoder[Class1Band] {
    import Class1Band._
    def apply(in: Class1Band): String = in match {
      case BelowLEL => "BelowLEL"
      case LELToET => "LELToET"
      case LELToPT => "LELToPT"
      case PTToUAP => "PTToUAP"
      case PTToUEL => "PTToUEL"
      case ETToUEL => "ETToUEL"
      case UAPToUEL => "UAPToUEL"
      case AboveUEL => "AboveUEL"
    }
  }

  implicit def class1BandKeyDecoder: KeyDecoder[Class1Band] = new KeyDecoder[Class1Band] {
    def apply(in: String): Option[Class1Band] = Class1Band.fromString(in)
  }

  implicit def dateKeyEncoder: KeyEncoder[LocalDate] = new KeyEncoder[LocalDate] {
    def apply(in: LocalDate): String = in.toString()
  }

  implicit def intervalKeyEncoder[A](implicit inner: KeyEncoder[A]): KeyEncoder[Interval[A]] = new KeyEncoder[Interval[A]] {
    def apply(i: Interval[A]): String = {

      val l = i.lowerBound match {
        case Closed(c) => "[" + inner(c)
        case Open(o) => "(" + inner(o)
        case EmptyBound() | Unbound() => "(inf"
      }

      val u = i.upperBound match {
        case Closed(c) => inner(c) + "]"
        case Open(o) => inner(o) + ")"
        case EmptyBound() | Unbound() => "inf)"          
      }

      l + "," + u
    }
  }

  implicit def charKeyEncoder: KeyEncoder[Char] = implicitly[KeyEncoder[String]].contramap(_.toString)

  implicit lazy val classFourEncoder: Encoder[ClassFour] = deriveEncoder[ClassFour]
  implicit lazy val classFourDecoder: Decoder[ClassFour] = deriveDecoder[ClassFour]

  implicit lazy val intervalMoneyEncoder: Encoder[Interval[Money]] = deriveEncoder[Interval[Money]]
  implicit lazy val intervalMoneyDecoder: Decoder[Interval[Money]] = deriveDecoder[Interval[Money]]

  implicit lazy val limitEncoder: Encoder[Limit] = deriveEncoder[Limit]
  implicit lazy val limitDecoder: Decoder[Limit] = deriveDecoder[Limit]

  implicit lazy val classTwoRatesEncoder: Encoder[ClassTwoRates] = deriveEncoder[ClassTwoRates]
  implicit lazy val classTwoRatesDecoder: Decoder[ClassTwoRates] = deriveDecoder[ClassTwoRates]

  implicit lazy val taxYearBandLimitsEncoder: Encoder[TaxYearBandLimits] = deriveEncoder[TaxYearBandLimits]
  implicit lazy val taxYearBandLimitsDecoder: Decoder[TaxYearBandLimits] = deriveDecoder[TaxYearBandLimits]

  implicit lazy val grossPayExceptionEncoder: Encoder[GrossPayException] = deriveEncoder[GrossPayException]
  implicit lazy val grossPayExceptionDecoder: Decoder[GrossPayException] = deriveDecoder[GrossPayException]

  implicit lazy val vagueRateDefinitionEncoder: Encoder[RateDefinition.VagueRateDefinition] = deriveEncoder[RateDefinition.VagueRateDefinition]
  implicit lazy val vagueRateDefinitionDecoder: Decoder[RateDefinition.VagueRateDefinition] = deriveDecoder[RateDefinition.VagueRateDefinition]

  implicit lazy val classTwoVagueEncoder: Encoder[ClassTwo.ClassTwoVague] = deriveEncoder[ClassTwo.ClassTwoVague]
  implicit lazy val classTwoVagueDecoder: Decoder[ClassTwo.ClassTwoVague] = deriveDecoder[ClassTwo.ClassTwoVague]

  implicit lazy val classThreeVagueEncoder: Encoder[ClassThree.ClassThreeVague] = deriveEncoder[ClassThree.ClassThreeVague]
  implicit lazy val classThreeVagueDecoder: Decoder[ClassThree.ClassThreeVague] = deriveDecoder[ClassThree.ClassThreeVague]

  implicit lazy val configurationPeriodEncoder: Encoder[ConfigurationPeriod] = deriveEncoder[ConfigurationPeriod]
  implicit lazy val configurationPeriodDecoder: Decoder[ConfigurationPeriod] = deriveDecoder[ConfigurationPeriod]

  implicit lazy val configurationEncoder: Encoder[Configuration] = deriveEncoder[Configuration]
  implicit lazy val configurationDecoder: Decoder[Configuration] = deriveDecoder[Configuration]

  def toJson(in: Configuration): Json = in.asJson

  implicit def dateKeyDecoder: KeyDecoder[LocalDate] = new KeyDecoder[LocalDate] {
    def apply(in: String): Option[LocalDate] = util.Try{LocalDate.parse(in)}.toOption
  }

  implicit def intervalKeyDecoder[A](implicit inner: KeyDecoder[A], order: spire.algebra.Order[A]): KeyDecoder[Interval[A]] = new KeyDecoder[Interval[A]] {
    def apply(key: String): Option[Interval[A]] = {
      key.split(",").toList match {
        case (l::h::Nil) =>
          val lP: Option[Bound[A]] = l match {
            case "(inf" | "[inf" => Some(Unbound())
            case x if x.startsWith("(") => inner(x.drop(1)).map(Open(_))
            case x if x.startsWith("[") => inner(x.drop(1)).map(Closed(_))              
            case _ => None
          }

          val hP: Option[Bound[A]] = h match {
            case "inf)" | "inf]" => Some(Unbound())
            case x if x.endsWith(")") => inner(x.dropRight(1)).map(Open(_))
            case x if x.endsWith("]") => inner(x.dropRight(1)).map(Closed(_))              
            case _ => None
          }
          (lP, hP).mapN(Interval.fromBounds(_,_))
        case _ => None
      }
    }
  }

  implicit def charKeyDecoder: KeyDecoder[Char] = new KeyDecoder[Char] {
    def apply(key: String): Option[Char] = key.toList match {
      case (h::Nil) => Some(h)
      case _ => None
    }
  }

  def fromJson(in: String): Either[Error,Configuration] = decode[Configuration](in)
}
